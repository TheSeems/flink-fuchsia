// Flat ESLint config (ESLint 9) following eslint-plugin-svelte v3's official setup. Lints TS + Svelte 5
// (incl. .svelte.ts rune modules). Formatting is Prettier's job, so eslint-config-prettier and the
// svelte prettier preset switch off stylistic rules to keep the two from fighting.
import { defineConfig } from "eslint/config";
import js from "@eslint/js";
import ts from "typescript-eslint";
import svelte from "eslint-plugin-svelte";
import globals from "globals";
import prettier from "eslint-config-prettier";
import svelteConfig from "./svelte.config.js";

export default defineConfig(
  { ignores: ["dist/", "node_modules/", "src/assets/"] },
  js.configs.recommended,
  ts.configs.recommended,
  svelte.configs.recommended,
  prettier,
  svelte.configs.prettier,
  {
    languageOptions: { globals: { ...globals.browser, ...globals.node } },
  },
  {
    // svelte-eslint-parser handles .svelte (and the .svelte.ts/.js rune modules); hand it the TS parser
    // for <script lang="ts"> and the project's svelte.config.js so preprocessors resolve.
    files: ["**/*.svelte", "**/*.svelte.ts", "**/*.svelte.js"],
    languageOptions: {
      parserOptions: { parser: ts.parser, extraFileExtensions: [".svelte"], svelteConfig },
    },
  },
  {
    rules: {
      // The api/* layer maps Flink's loosely-typed REST JSON; `any` at that boundary is deliberate.
      "@typescript-eslint/no-explicit-any": "off",
      // Surface dead bindings, but allow intentionally-unused names prefixed with _.
      "@typescript-eslint/no-unused-vars": ["warn", { argsIgnorePattern: "^_", varsIgnorePattern: "^_" }],
    },
  },
  {
    files: ["**/*.svelte"],
    rules: {
      // Reading a rune as a bare statement (e.g. `pollTick;`) registers an $effect dependency — a
      // deliberate Svelte 5 idiom, not a dead expression.
      "@typescript-eslint/no-unused-expressions": "off",
      // Keys matter for reorderable/stateful lists (those already have them); warn rather than error so
      // static config/nav lists, where an index-key would be an anti-pattern, don't fail the build.
      "svelte/require-each-key": "warn",
    },
  },
);
