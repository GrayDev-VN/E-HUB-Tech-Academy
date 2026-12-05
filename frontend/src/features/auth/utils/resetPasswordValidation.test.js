import assert from "node:assert/strict";
import test from "node:test";
import {
  readAuthLocation,
  toResetPasswordRequest,
  validateResetPasswordField,
} from "./resetPasswordValidation.js";

const values = { newPassword: "learning123", confirmPassword: "learning123" };

test("new password rejects blank and short values", () => {
  for (const password of ["", "        ", "1234567"]) {
    assert.ok(validateResetPasswordField("newPassword", password, values));
  }
  assert.equal(validateResetPasswordField("newPassword", "12345678", values), "");
});

test("confirmation must match the latest password exactly", () => {
  assert.ok(validateResetPasswordField("confirmPassword", "", values));
  assert.ok(validateResetPasswordField("confirmPassword", "learning123 ", values));
  assert.equal(validateResetPasswordField("confirmPassword", "learning123", values), "");
  assert.ok(
    validateResetPasswordField("confirmPassword", "learning123", {
      ...values,
      newPassword: "changed123",
    }),
  );
});

test("reset request contains only token/newPassword and preserves password spaces", () => {
  assert.deepEqual(
    toResetPasswordRequest("sample-token", {
      newPassword: " secret password ",
      confirmPassword: " secret password ",
      email: "a@example.com",
    }),
    {
      token: "sample-token",
      newPassword: " secret password ",
    },
  );
  for (const token of [undefined, "", "   "]) {
    assert.throws(() => toResetPasswordRequest(token, values));
  }
});

test("opens reset screen only for its path and decodes an opaque token", () => {
  assert.deepEqual(
    readAuthLocation({ pathname: "/reset-password", search: "?token=sample%2Btoken%3D" }),
    { view: "reset-password", token: "sample+token=" },
  );
  assert.deepEqual(readAuthLocation({ pathname: "/reset-password/", search: "" }), {
    view: "reset-password",
    token: "",
  });
  assert.deepEqual(readAuthLocation({ pathname: "/", search: "?token=sample" }), {
    view: "login",
    token: "",
  });
});
