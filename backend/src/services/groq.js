import { createMockProject, parseJsonResponse } from "../utils/projectFactory.js";

const GROQ_BASE_URL = "https://api.groq.com/openai/v1/chat/completions";

export async function generateProject({ prompt, projectName, stack }) {
  const apiKey = process.env.GROQ_API_KEY?.trim();
  if (!apiKey) {
    return createMockProject({ prompt, projectName, stack });
  }

  const systemPrompt = `
You are a senior software engineer and code generator.
Return STRICT JSON only, without markdown fences, with this exact shape:

{
  "projectName": "string",
  "summary": "string",
  "files": {
    "relative/path.ext": "file content"
  }
}

Rules:
- Write production-ready code.
- Keep code clean and well structured.
- Use only code files and configuration files relevant to the request.
- Use double-quoted JSON strings.
- No explanations, no markdown, no code fences.
- If the user asks for an Android app, include Kotlin files and any XML or Gradle files needed.
- If the user asks for backend code, include the server, routes, services and models as needed.
`.trim();

  const body = {
    model: "openai/gpt-oss-20b",
    messages: [
      { role: "system", content: systemPrompt },
      {
        role: "user",
        content: `Project name: ${projectName || "auto"}\nStack: ${stack || "web"}\nRequest: ${prompt}`
      }
    ],
    temperature: 0.2
  };

  const response = await fetch(GROQ_BASE_URL, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json"
    },
    body: JSON.stringify(body)
  });

  if (!response.ok) {
    const text = await response.text();
    throw new Error(`Groq request failed (${response.status}): ${text.slice(0, 500)}`);
  }

  const data = await response.json();
  const content = data?.choices?.[0]?.message?.content ?? "";
  const parsed = parseJsonResponse(content);

  if (!parsed?.files || typeof parsed.files !== "object") {
    return createMockProject({ prompt, projectName, stack, note: "fallback_after_invalid_model_output" });
  }

  return {
    projectName: parsed.projectName || projectName || "generated-project",
    summary: parsed.summary || "",
    files: parsed.files
  };
}
