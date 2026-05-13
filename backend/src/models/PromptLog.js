import mongoose from "mongoose";

const promptLogSchema = new mongoose.Schema(
  {
    prompt: { type: String, required: true },
    stack: { type: String, default: "web" },
    success: { type: Boolean, default: false },
    projectId: { type: mongoose.Schema.Types.ObjectId, ref: "Project", default: null },
    error: { type: String, default: "" }
  },
  { timestamps: true }
);

export default mongoose.model("PromptLog", promptLogSchema);
