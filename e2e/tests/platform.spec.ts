import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";

async function noSeriousViolations(page: Page) {
  const { violations } = await new AxeBuilder({ page }).analyze();
  expect(violations.filter((v) => v.impact === "serious" || v.impact === "critical").map((v) => v.id)).toEqual([]);
}

async function signIn(page: Page, who: "Student" | "Instructor") {
  await page.goto("/");
  await page.getByRole("button", { name: who, exact: true }).click();
  await page.locator("#password").fill("Demo-pass-2026");
  await page.locator("#kc-login").click();
  await expect(page.getByRole("button", { name: "Sign out" })).toBeVisible();
}

test("a student is declined, pays, studies and sees one receipt paid", async ({ page }) => {
  await signIn(page, "Student");
  await page.getByRole("link", { name: "Spring Security from the ground up" }).click();
  await page.getByRole("radio", { name: "Card that is declined" }).check();
  await page.getByRole("button", { name: "Pay and enrol" }).click();
  await expect(page.getByRole("alert")).toContainText("declined");
  await page.getByRole("radio", { name: "Card that pays" }).check();
  await page.getByRole("button", { name: "Pay and enrol" }).click();
  await page.getByRole("button", { name: "Mark as done" }).first().click();
  await expect(page.getByRole("status")).toHaveText("1 of 3 lessons done");
  await noSeriousViolations(page);

  await page.getByRole("link", { name: "My learning", exact: true }).first().click();
  await expect(page.getByRole("cell", { name: "Paid" })).toHaveCount(1);
  await expect(page.getByRole("cell", { name: "Declined" })).toHaveCount(1);
});

test("finishing a course gives a certificate anyone can check", async ({ page, browser }) => {
  await signIn(page, "Student");
  await page.getByRole("link", { name: "Spring Security from the ground up" }).click();
  // Already bought by the test above; open it from the course page or buy it when run alone.
  const open = page.getByRole("link", { name: /Go to (the )?lessons|Continue/ });
  const pay = page.getByRole("button", { name: "Pay and enrol" });
  await expect(open.or(pay).first()).toBeVisible();
  if (await pay.isVisible()) await pay.click();
  else await open.click();
  const remaining = page.getByRole("button", { name: "Mark as done" });
  await expect(page.getByRole("status")).toContainText("lessons done");
  for (let left = await remaining.count(); left > 0; left--) {
    await remaining.first().click();
    await expect(remaining).toHaveCount(left - 1);
  }
  const link = await page.getByRole("link", { name: "View your certificate" }).getAttribute("href");

  const employer = await (await browser.newContext()).newPage();
  await employer.goto(link!);
  await expect(employer.getByRole("heading", { level: 2, name: "Spring Security from the ground up" })).toBeVisible();
  await expect(employer.getByText("Certificate of completion")).toBeVisible();
});

test("an instructor publishes a course that anyone can then read about", async ({ page }) => {
  await signIn(page, "Instructor");
  await page.getByRole("link", { name: "Teach" }).click();
  const title = `Testing with containers ${Date.now()}`;
  await page.getByLabel("Title", { exact: true }).fill(title);
  await page.getByLabel("Summary").fill("A short course made by the browser test.");
  await page.getByRole("button", { name: "Create draft" }).click();
  const course = page.getByRole("listitem").filter({ hasText: title });
  await course.getByRole("button", { name: "Add a lesson" }).click();
  await course.getByLabel("Lesson title").fill("First lesson");
  await course.getByLabel("Lesson text").fill("Words.");
  await course.getByRole("button", { name: "Save lesson" }).click();
  await course.getByRole("button", { name: "Publish" }).click();
  await expect(course).toContainText("Published");

  await page.getByRole("button", { name: "Sign out" }).click();
  await page.getByLabel("Search courses").fill(title);
  await expect(page.getByRole("link", { name: title })).toBeVisible();
});

test("the gateway keeps internal routes and private data closed", async ({ request }) => {
  expect((await request.get("/api/courses")).status()).toBe(200);
  expect((await request.get("/api/enrolments")).status()).toBe(401);
  expect((await request.get("/api/courses/mine")).status()).toBe(401);
  // No route leads to /internal from outside.
  expect((await request.post("/api/internal/charges", { data: {} })).status()).not.toBe(200);
});

for (const width of [1280, 360]) {
  test(`pages pass axe and fit at ${width}px`, async ({ page }) => {
    await page.setViewportSize({ width, height: 800 });
    await signIn(page, "Instructor");
    for (const path of ["/", "/courses/1", "/learning", "/teach"]) {
      await page.goto(path);
      await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
      await expect(page.getByText("Loading")).toHaveCount(0);
      await noSeriousViolations(page);
      expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth), path).toBeLessThanOrEqual(0);
    }
  });
}
