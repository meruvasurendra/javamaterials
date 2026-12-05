# Spring AI 2.1.0 order support lab

Requires JDK 21, Maven, and an OpenAI API key with access to the configured chat model. The app binds to localhost for local learning. Use fictional input. Calls to the model provider may incur charges.

## Run

Set `OPENAI_API_KEY` in your terminal and optionally set `OPENAI_CHAT_MODEL` to a model accessible to that key. Keep the key out of committed files. In Windows PowerShell, use `$env:OPENAI_API_KEY = "your-key"` and use `curl.exe` for the request examples. In a POSIX shell, use `export OPENAI_API_KEY="your-key"`. From `spring-ai-lab/`:

```sh
mvn compile
mvn spring-boot:run
```

```sh
curl -sS http://localhost:8080/api/support/grounded \
  -H 'Content-Type: application/json' \
  -d '{"text":"When can I cancel my order?"}'

curl -N http://localhost:8080/api/support/stream \
  -H 'Content-Type: application/json' \
  -d '{"text":"Write a short greeting."}'
```

| Route (POST) | Behavior |
| --- | --- |
| `/api/support/ask` | Validates a question and gets a text answer |
| `/api/support/triage` | Converts output to a Java record and checks required values |
| `/api/support/stream` | Sends text deltas as SSE and emits a completion event on success |
| `/api/support/grounded` | Retrieves fixed, fictional policies by keyword, then supplies evidence to the model |
| `/api/support/with-tools` | Allows the model to request one read-only public policy tool |

The grounded route returns **retrieved** source IDs, not claim-level citations. Send “What are the store hours?” to see a deterministic no-evidence response with an empty source list and no model call. The stream’s timeout is an idle-gap limit. The blocking model endpoints bound waiting at the HTTP layer; provider-side timeouts and cancellation need separate configuration. Tools are read-only in this lab. The course shows how to replace keyword lookup with vector search and where authorization belongs in a multi-user deployment.
