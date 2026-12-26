import test from "node:test";
import assert from "node:assert/strict";
import {
  createAdminPreview,
  changeUserStatus,
  previewRevenue,
  validateAdminFile,
} from "./adminService.js";

test("preview refuses locking the last active administrator without changing users", () => {
  const { users } = createAdminPreview();
  const before = structuredClone(users);
  assert.throws(() => changeUserStatus(users, "user-admin"), /409/);
  assert.deepEqual(users, before);
  const twoAdmins = [...users, { id: "second-admin", role: "ADMIN", status: "ACTIVE" }];
  const updated = changeUserStatus(twoAdmins, "user-admin");
  assert.equal(updated.find((user) => user.id === "user-admin").status, "BLOCKED");
  assert.equal(twoAdmins[0].status, "ACTIVE");
});

test("blocking and reopening a learner preserves identity and enrollment", () => {
  const { users } = createAdminPreview();
  const blocked = changeUserStatus(users, "user-linh");
  assert.equal(blocked[1].status, "BLOCKED");
  assert.deepEqual(changeUserStatus(blocked, "user-linh"), users);
});

test("only successful payments and refunds affect revenue, approval alone does not", () => {
  const { orders, refunds } = createAdminPreview();
  assert.deepEqual(previewRevenue(orders, refunds), { gross: 250000, refund: 0, net: 250000 });
  assert.equal(
    previewRevenue(
      orders,
      refunds.map((item) => ({ ...item, status: "APPROVED" })),
    ).net,
    250000,
  );
  assert.equal(
    previewRevenue(
      orders,
      refunds.map((item) => ({ ...item, status: "SUCCESS" })),
    ).net,
    150000,
  );
});

test("media selection checks MIME, extension, empty file and current backend size limit", () => {
  const video = { name: "intro.MP4", type: "video/mp4", size: 1024 };
  assert.equal(validateAdminFile(video, "video"), "intro.MP4");
  assert.throws(
    () => validateAdminFile({ ...video, name: "payload.exe" }, "video"),
    /không hợp lệ/,
  );
  assert.throws(() => validateAdminFile({ ...video, type: "text/plain" }, "video"), /không hợp lệ/);
  assert.throws(() => validateAdminFile({ ...video, size: 0 }, "video"), /có nội dung/);
  assert.throws(() => validateAdminFile({ ...video, size: 512 * 1024 * 1024 + 1 }, "video"), /512 MB/);
  assert.equal(validateAdminFile({ ...video, size: 512 * 1024 * 1024 }, "video"), video.name);
  assert.throws(() => validateAdminFile(video, "attachment"), /không hợp lệ/);
});

test("opening a new preview restores fixtures rather than sharing prior edits", () => {
  const first = createAdminPreview();
  first.courses[0].attachments.push({ id: "sample", name: "sample.pdf" });
  assert.deepEqual(createAdminPreview().courses[0].attachments, []);
});
