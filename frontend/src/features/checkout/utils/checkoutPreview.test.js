import test from "node:test";
import assert from "node:assert/strict";
import { checkoutUrl, isCheckoutPath, readCheckoutCourseId } from "../../../lib/routes.js";
import { remainingSeconds, formatCountdown } from "./checkoutPreview.js";

test("checkout URLs round trip a course ID without accepting nested paths", () => {
  assert.equal(readCheckoutCourseId(checkoutUrl("demo-microservices")), "demo-microservices");
  assert.equal(readCheckoutCourseId("/checkout/demo-java/"), "demo-java");
  for (const path of ["/checkout", "/checkout/", "/courses/demo-java", "/checkout/demo-java/pay"]) {
    assert.equal(isCheckoutPath(path), false);
    assert.equal(readCheckoutCourseId(path), null);
  }
});
test("invalid encoding and path separators fail safely", () => {
  for (const path of ["/checkout/%E0%A4", "/checkout/%2F", "/checkout/demo%5Cjava"])
    assert.equal(readCheckoutCourseId(path), null);
});
test("countdown uses the expiration instant, never goes negative and rounds partial seconds up", () => {
  const now = 100000;
  assert.equal(remainingSeconds(now + 900000, now), 900);
  assert.equal(remainingSeconds(now + 1, now), 1);
  assert.equal(remainingSeconds(now, now), 0);
  assert.equal(remainingSeconds(now - 1000, now), 0);
  assert.equal(remainingSeconds(NaN, now), 0);
  assert.equal(formatCountdown(900), "15:00");
  assert.equal(formatCountdown(61), "01:01");
  assert.equal(formatCountdown(0), "00:00");
});
