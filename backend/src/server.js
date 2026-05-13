import express from "express";
import cors from "cors";
import dotenv from "dotenv";
import mongoose from "mongoose";
import { generateProject } from "./services/groq.js";
import { slugify } from "./utils/slugify.js";
import Project from "./models/Project.js";
import PromptLog from "./models/PromptLog.js";

dotenv.config();

const app = express();
app.use(cors());
app.use(express.json({ limit: "2mb" }));

const PORT = Number(process.env.PORT || 3000);

async function connectMongo() {
  if (!process.env.MONGO_URI) return;
  try {
    await mongoose.connect(process.env.MONGO_URI);
    console.log("MongoDB connected");
  } catch (error) {
    console.warn("MongoDB disabled:", error.message);
  }
}

app.get("/health", (_req, res) => {
  res.json({ ok: true, service: "ai-code-studio-backend" });
});

app.post("/api/generate", async (req, res) => {
  const prompt = String(req.body?.prompt || "").trim();
  const projectName = String(req.body?.projectName || "").trim();
  const stack = String(req.body?.stack || "web").trim();

  if (!prompt) {
    return res.status(400).json({ error: "prompt is required" });
  }

  try {
    const result = await generateProject({ prompt, projectName, stack });

    if (mongoose.connection.readyState === 1) {
      const doc = await Project.create({
        name: result.projectName,
        slug: slugify(result.projectName),
        stack,
        prompt,
        summary: result.summary,
        files: result.files
      });

      await PromptLog.create({
        prompt,
        stack,
        projectId: doc._id,
        success: true
      });
    }

    return res.json(result);
  } catch (error) {
    if (mongoose.connection.readyState === 1) {
      await PromptLog.create({
        prompt,
        stack,
        success: false,
        error: error.message
      }).catch(() => {});
    }

    return res.status(500).json({
      error: "generation_failed",
      message: error.message
    });
  }
});

app.post("/api/save", async (req, res) => {
  const { projectName, stack, prompt, summary, files } = req.body || {};
  if (!projectName || !files) {
    return res.status(400).json({ error: "projectName and files are required" });
  }

  const payload = {
    name: projectName,
    slug: slugify(projectName),
    stack: stack || "unknown",
    prompt: prompt || "",
    summary: summary || "",
    files
  };

  if (mongoose.connection.readyState === 1) {
    const doc = await Project.create(payload);
    return res.json({ ok: true, id: doc._id });
  }

  return res.json({ ok: true, saved: false, reason: "mongodb_not_connected", payload });
});

app.post("/api/patch", async (req, res) => {
  const { prompt, projectName, stack, files } = req.body || {};
  try {
    const result = await generateProject({
      prompt: `Patch the existing project with these instructions: ${prompt}\nCurrent project name: ${projectName || ""}\nStack: ${stack || ""}\nExisting files: ${JSON.stringify(files || {})}`,
      projectName: projectName || "patched-project",
      stack: stack || "web"
    });
    return res.json(result);
  } catch (error) {
    return res.status(500).json({ error: "patch_failed", message: error.message });
  }
});

connectMongo().finally(() => {
  app.listen(PORT, () => {
    console.log(`Backend running on port ${PORT}`);
  });
});
