import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";

test("server entry exists", () => {
  assert.equal(fs.existsSync(new URL("../server.js", import.meta.url)), true);
});
test("public app files exist", () => {
  for (const file of ["index.html", "app.js", "style.css"]) {
    assert.equal(fs.existsSync(new URL("../public/" + file, import.meta.url)), true, file);
  }
});
test("package scripts are valid JSON", () => {
  const pkg = JSON.parse(fs.readFileSync(new URL("../package.json", import.meta.url), "utf8"));
  assert.equal(typeof pkg.scripts.start, "string");
  assert.equal(typeof pkg.scripts.test, "string");
});
