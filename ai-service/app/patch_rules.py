"""Offline patch generation. Handles ONE pattern: a wrong arithmetic operator
in a 'return a OP b;' statement. Anything else returns NO_PATCH."""
import re
from typing import Optional

from .models import DiagnosisRequest, FilePatch, PatchResponse
from .rules import _top_suspect, diagnose

_RETURN_OP = re.compile(r"(return\s+\w+\s*)([+\-*/])(\s*\w+\s*;)")
_OPPOSITE = {"+": "-", "-": "+", "*": "/", "/": "*"}

_NOTE = "Produced by the offline rule-based patcher (one pattern only, not an AI model)."


def _flip_operator(snippet: str) -> Optional[str]:
    lines = snippet.split("\n")
    for i, line in enumerate(lines):
        code, sep, comment = line.partition("//")
        m = _RETURN_OP.search(code)
        if m:
            new_code = code[:m.start(2)] + _OPPOSITE[m.group(2)] + code[m.end(2):]
            lines[i] = new_code + sep + comment
            return "\n".join(lines)
    return None


def no_patch(reason: str, source: str = "rules") -> PatchResponse:
    return PatchResponse(source=source, status="NO_PATCH", confidence="LOW",
                         explanation=reason, notes=[_NOTE])


def generate_patch_rules(req: DiagnosisRequest) -> PatchResponse:
    suspect = _top_suspect(req)
    if suspect is None or not suspect.sourceSnippet:
        return no_patch("No suspect source code was provided, so no patch can be made.")
    if "(truncated)" in suspect.sourceSnippet:
        return no_patch("The suspect code was truncated, so a safe patch cannot be made.")

    diagnosis = diagnose(req)
    if diagnosis.category != "WRONG_OPERATOR":
        return no_patch("The offline patcher only handles wrong-operator bugs. "
                        f"This failure was classified as {diagnosis.category}.")

    original = suspect.sourceSnippet
    suggested = _flip_operator(original)
    if suggested is None or suggested == original:
        return no_patch("Could not find a simple 'return a OP b;' statement to change.")

    where = f"{suspect.className}.{suspect.methodName}()" if suspect.methodName else suspect.className
    explanation = (f"The test failed with: {req.exceptionMessage}. "
                   f"The arithmetic operator in {where} was changed to its opposite. "
                   "This is only a guess until the tests pass.")
    patch = FilePatch(filePath=suspect.filePath, className=suspect.className,
                      methodName=suspect.methodName, startLine=suspect.startLine,
                      endLine=suspect.endLine, originalCode=original,
                      suggestedCode=suggested, explanation=explanation)
    return PatchResponse(source="rules", status="PROPOSED", confidence="MEDIUM",
                         explanation=explanation, patches=[patch],
                         filesAffected=[suspect.filePath],
                         notes=[_NOTE, "Not verified. Apply it in a sandbox and re-run the tests."])