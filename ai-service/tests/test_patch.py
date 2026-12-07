from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)

SNIPPET = ("    public int add(int a, int b) {\n"
           "        return a - b; // deliberate bug: should be a + b\n"
           "    }\n")

REQ = {
    "testClass": "demo.CalculatorTest",
    "testMethod": "addsTwoNumbers",
    "exceptionType": "org.opentest4j.AssertionFailedError",
    "exceptionMessage": "expected: <5> but was: <-1>",
    "stackTrace": [],
    "suspects": [{
        "filePath": "src/main/java/demo/Calculator.java",
        "className": "demo.Calculator",
        "methodName": "add",
        "startLine": 5,
        "endLine": 7,
        "score": 0.65,
        "confidence": "MEDIUM",
        "reasons": ["Called by the failing test"],
        "sourceSnippet": SNIPPET,
    }],
}


def test_wrong_operator_gets_a_patch():
    body = client.post("/patch", json=REQ).json()
    assert body["status"] == "PROPOSED"
    assert body["source"] == "rules"
    patch = body["patches"][0]
    assert patch["originalCode"] == SNIPPET
    assert "return a + b;" in patch["suggestedCode"]
    assert (patch["startLine"], patch["endLine"]) == (5, 7)
    assert body["filesAffected"] == ["src/main/java/demo/Calculator.java"]


def test_only_the_operator_changes():
    patch = client.post("/patch", json=REQ).json()["patches"][0]
    assert patch["suggestedCode"] == SNIPPET.replace("a - b;", "a + b;")


def test_null_pointer_gets_no_patch():
    req = dict(REQ, exceptionType="java.lang.NullPointerException", exceptionMessage="")
    body = client.post("/patch", json=req).json()
    assert body["status"] == "NO_PATCH"
    assert body["patches"] == []


def test_no_suspects_gets_no_patch():
    body = client.post("/patch", json=dict(REQ, suspects=[])).json()
    assert body["status"] == "NO_PATCH"


def test_truncated_snippet_gets_no_patch():
    suspect = dict(REQ["suspects"][0], sourceSnippet=SNIPPET + "// ... (truncated)\n")
    body = client.post("/patch", json=dict(REQ, suspects=[suspect])).json()
    assert body["status"] == "NO_PATCH"


def test_invalid_request_is_rejected():
    assert client.post("/patch", json={"testMethod": "x"}).status_code == 422


def test_llm_mode_without_key_falls_back_to_rules(monkeypatch):
    monkeypatch.setenv("AI_MODE", "llm")
    monkeypatch.delenv("ANTHROPIC_API_KEY", raising=False)
    body = client.post("/patch", json=REQ).json()
    assert body["source"] == "rules"
    assert body["status"] == "PROPOSED"
    assert any("LLM mode was requested but failed" in n for n in body["notes"])