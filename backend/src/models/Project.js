import mongoose from "mongoose";

const projectSchema = new mongoose.Schema(
  {
    name: { type: String, required: true },
    slug: { type: String, required: true, index: true },
    stack: { type: String, default: "web" },
    prompt: { type: String, default: "" },
    summary: { type: String, default: "" },
    files: { type: mongoose.Schema.Types.Mixed, required: true }
  },
  { timestamps: true }
);

export default mongoose.model("Project", projectSchema);
