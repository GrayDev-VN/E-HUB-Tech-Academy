import test from "node:test";
import assert from "node:assert/strict";
import {
  isPaymentConfirmationPath,
  paymentConfirmationUrl,
  readConfirmationCourseId,
  isCheckoutPath,
} from "../../../lib/routes.js";
import { createConfirmationPreview, confirmationReceiptText } from "./paymentConfirmation.js";

test("confirmation route preserves the course ID and is separate from checkout", () => {
  for (const id of ["demo-microservices", "id with space"]) {
    const path = paymentConfirmationUrl(id);
    assert.equal(isPaymentConfirmationPath(path), true);
    assert.equal(isCheckoutPath(path), false);
    assert.equal(readConfirmationCourseId(path), id);
    assert.equal(readConfirmationCourseId(`${path}/`), id);
  }
});
test("malformed and nested confirmation URLs cannot select a course", () => {
  for (const path of [
    "/checkout/demo-java",
    "/checkout/demo-java/confirmation/extra",
    "/checkout/%2F/confirmation",
    "/checkout/%ZZ/confirmation",
  ])
    assert.equal(readConfirmationCourseId(path), null);
});
test("receipt uses the selected course amount and supplied confirmation time", () => {
  const course = { id: "demo-java", title: "Example course", price: 123456 };
  const confirmedAt = "2026-12-04T05:00:00.000Z";
  const receipt = createConfirmationPreview(course, confirmedAt);
  assert.equal(receipt.amount, 123456);
  assert.equal(receipt.confirmedAt, confirmedAt);
  assert.ok(receipt.orderCode.includes("DEMO"));
  const text = confirmationReceiptText(receipt, course.title);
  assert.ok(text.includes(course.title));
  assert.ok(text.includes(receipt.orderCode));
  assert.ok(text.includes("123.456"));
  assert.ok(text.includes("12:00"));
  assert.ok(text.includes("MINH HỌA"));
});
