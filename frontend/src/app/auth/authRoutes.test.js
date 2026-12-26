import assert from "node:assert/strict";
import test from "node:test";
import { authPathFor, isAuthPath, readAuthRoute } from "./authRoutes.js";

test("auth URLs open the corresponding form directly", () => {
  assert.equal(authPathFor("login"), "/login");
  assert.equal(authPathFor("register"), "/register");
  assert.equal(readAuthRoute({ pathname: "/register/" }).view, "register");
  assert.equal(readAuthRoute({ pathname: "/forgot-password" }).view, "forgot-password");
  assert.equal(isAuthPath("/courses"), false);
});

test("email confirmation opens login and uses a token from the fragment", () => {
  assert.deepEqual(readAuthRoute({ pathname: "/login", hash: "#verify=example" }), {
    view: "login", verificationToken: "example", verification: undefined,
  });
  assert.equal(readAuthRoute({ pathname: "/verify-email", hash: "#previous-token" }).view, "login");
  assert.equal(readAuthRoute({ pathname: "/login", search: "?verify=example" }).verificationToken, "");
});
