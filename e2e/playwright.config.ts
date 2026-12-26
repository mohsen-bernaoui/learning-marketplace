import { defineConfig, devices } from "@playwright/test";

export default defineConfig({
  testDir: "./tests",
  workers: 1,
  timeout: 90_000,
  retries: 0,
  use: { ...devices["Desktop Chrome"], baseURL: "http://localhost:4800", trace: "retain-on-failure" },
});
