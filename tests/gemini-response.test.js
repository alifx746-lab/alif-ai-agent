import test from "node:test";
import assert from "node:assert/strict";
import { extractInteractionText } from "../js/gemini.js";

test("reads text from REST model_output steps", () => {
  const response = {
    steps: [
      { type: "thought", summary: "internal summary" },
      { type: "model_output", content: [{ type: "text", text: "হ্যালো, NEXORA AI!" }] }
    ]
  };
  assert.equal(extractInteractionText(response), "হ্যালো, NEXORA AI!");
});

test("combines multiple text parts from model output", () => {
  const response = {
    steps: [{
      type: "model_output",
      content: [
        { type: "text", text: "প্রথম অংশ" },
        { type: "image", data: "ignored" },
        { type: "text", text: "দ্বিতীয় অংশ" }
      ]
    }]
  };
  assert.equal(extractInteractionText(response), "প্রথম অংশ\nদ্বিতীয় অংশ");
});

test("supports SDK-style output_text response", () => {
  assert.equal(extractInteractionText({ output_text: "  Success  " }), "Success");
});

test("returns empty for non-text or missing model output", () => {
  assert.equal(extractInteractionText({ steps: [{ type: "thought", summary: "not user output" }] }), "");
  assert.equal(extractInteractionText(null), "");
});
