import assert from "node:assert/strict";
import test from "node:test";
import { toRegisterRequest, validateRegisterField } from "./registerValidation.js";

const validValues = {
  displayName: "Minh Anh",
  email: "learner@example.com",
  password: "learning123",
  confirmPassword: "learning123",
};

test("requires a nonblank display name and accepts Vietnamese names", () => {
  assert.ok(validateRegisterField("displayName", "   ", validValues));
  assert.equal(validateRegisterField("displayName", "Nguyễn Minh Anh", validValues), "");
});

test("rejects blank, malformed and whitespace-containing emails", () => {
  for (const email of ["", "   ", "learner", "a@b", "a b@example.com", "a@@example.com"]) {
    assert.ok(validateRegisterField("email", email, validValues));
  }
  assert.equal(validateRegisterField("email", " learner+test@example.com ", validValues), "");
});

test("enforces the current eight-character password rule", () => {
  for (const password of ["", "        ", "1234567"]) {
    assert.ok(validateRegisterField("password", password, validValues));
  }
  assert.equal(validateRegisterField("password", "12345678", validValues), "");
});

test("confirmation must match exactly, including spaces", () => {
  assert.ok(validateRegisterField("confirmPassword", "", validValues));
  assert.ok(validateRegisterField("confirmPassword", "learning123 ", validValues));
  assert.equal(validateRegisterField("confirmPassword", "learning123", validValues), "");
});

test("changing the original password invalidates an old confirmation", () => {
  const changed = { ...validValues, password: "changed123" };
  assert.ok(validateRegisterField("confirmPassword", changed.confirmPassword, changed));
});

test("request trims name/email, preserves password, and excludes UI/security fields", () => {
  const input = {
    ...validValues,
    email: " learner@example.com ",
    displayName: " Minh Anh ",
    password: " secret password ",
    confirmPassword: " secret password ",
    role: "ADMIN",
    status: "ACTIVE",
  };
  assert.deepEqual(toRegisterRequest(input), {
    email: "learner@example.com",
    displayName: "Minh Anh",
    password: " secret password ",
  });
  assert.equal(input.email, " learner@example.com ");
});
