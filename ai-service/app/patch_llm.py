"""Optional LLM patch generation. Any problem raises LlmError so the caller
can fall back to the offline rules."""
import json
import os
import re

import httpx

from .llm import API_URL, DEFAULT_MODEL, LlmError
from .models import DiagnosisRequest, FilePatch, PatchResponse
from .rules import _top_suspect


def _balanced(code: str) -> bool:
    return code.count("{") == code.count("}") and code.count("(") == code.count(")")


def patch_with_llm(req: DiagnosisRequest) -> PatchResponse:
    key = os.getenv("ANTHROPIC_API_KEY")
    if not key:
        raise LlmError("ANTHROPIC_API_KEY is not set")

    suspect = _top_suspect(req)
    if suspect is None or not suspect.sourceSnippet or "(truncated)" in suspect.sourceSnippet:
        raise LlmError("no usable suspect code")
    original = suspect.sourceSnippet

    prompt = (
        "A Java unit test failed. Fix the bug by rewriting ONLY the code below.\n"
        "Keep the same method signature. Do not add imports or new methods.\n\n"
        f"Failed test: {req.testClass}.{req.testMethod}\n"
        f"Exception: {req.exceptionType}\nMessage: {req.exceptionMessage}\n\n"
        f"Code to fix ({suspect.filePath}, lines {suspect.startLine}-{suspect.endLine}):\n"
        f"```java\n{original}\n```\n\n"
        'Reply with ONLY a JSON object, no markdown, with keys "suggestedCode" '
        '(the full corrected replacement for the code above) and "explanation" '
        "(one or two simple sentences)."
    )
    try:
        resp = httpx.post(
            API_URL,
            headers={"x-api-key": key, "anthropic-version": "2023-06-01",
                     "content-type": "application/json"},
            json={"model": os.getenv("ANTHROPIC_MODEL", DEFAULT_MODEL), "max_tokens": 1500,
                  "messages": [{"role": "user", "content": prompt}]},
            timeout=60,
        )
        resp.raise_for_status()
        text = "".join(b.get("text", "") for b in resp.json().get("content", []))
        text = re.sub(r"^```(?:json)?|```$", "", text.strip(), flags=re.MULTILINE).strip()
        data = json.loads(text)
    except (httpx.HTTPError, ValueError, KeyError) as e:
        raise LlmError(f"LLM call failed: {e}") from e

    suggested = str(data.get("suggestedCode", ""))
    if not suggested.strip():
        raise LlmError("LLM returned no code")
    if suggested.strip() == original.strip():
        raise LlmError("LLM returned unchanged code")
    if not _balanced(suggested):
        raise LlmError("LLM code has unbalanced brackets")
    if original.endswith("\n") and not suggested.endswith("\n"):
        suggested += "\n"

    explanation = str(data.get("explanation", "")) or "Patch proposed by the LLM."
    patch = FilePatch(filePath=suspect.filePath, className=suspect.className,
                      methodName=suspect.methodName, startLine=suspect.startLine,
                      endLine=suspect.endLine, originalCode=original,
                      suggestedCode=suggested, explanation=explanation)
    return PatchResponse(source="llm", status="PROPOSED", confidence="LOW",
                         explanation=explanation, patches=[patch],
                         filesAffected=[suspect.filePath],
                         notes=["Produced by an LLM. Not trusted until the tests pass."])