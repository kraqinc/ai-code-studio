export function parseJsonResponse(raw) {
  const cleaned = String(raw || "")
    .replace(/^```json\s*/i, "")
    .replace(/^```\s*/i, "")
    .replace(/\s*```$/i, "")
    .trim();

  const direct = tryParse(cleaned);
  if (direct) return direct;

  const start = cleaned.indexOf("{");
  const end = cleaned.lastIndexOf("}");
  if (start >= 0 && end > start) {
    return tryParse(cleaned.slice(start, end + 1));
  }

  return null;
}

function tryParse(text) {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}

export function createMockProject({ prompt, projectName, stack, note = "" }) {
  const name = normalizeProjectName(projectName || prompt);
  const isAndroid = /android|kotlin|apk/i.test(stack || prompt);
  const isBackend = /backend|node|api|server/i.test(stack || prompt);
  const files = isAndroid
    ? {
        "MainActivity.kt": `package com.example.generated\n\nfun main() {\n    println("Hello from ${name}")\n}\n`,
        "README.md": `# ${name}\n\n${prompt}\n`
      }
    : isBackend
      ? {
          "server.js": `console.log("Backend starter for ${name}");\n`,
          "README.md": `# ${name}\n\n${prompt}\n`
        }
      : {
          "index.html": `<!doctype html>\n<html>\n  <head>\n    <meta charset="utf-8" />\n    <meta name="viewport" content="width=device-width, initial-scale=1" />\n    <title>${name}</title>\n  </head>\n  <body>\n    <h1>${name}</h1>\n    <p>${prompt}</p>\n  </body>\n</html>\n`,
          "style.css": `body { font-family: system-ui, sans-serif; margin: 40px; }\n`,
          "app.js": `console.log("Hello from ${name}");\n`
        };

  return {
    projectName: name,
    summary: note ? `Mock project generated (${note}).` : "Mock project generated.",
    files
  };
}

function normalizeProjectName(value) {
  const base = String(value || "generated-project")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
  return base || "generated-project";
}
