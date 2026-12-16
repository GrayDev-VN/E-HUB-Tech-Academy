export function timeLabel(value) {
  return new Intl.DateTimeFormat("vi-VN", { dateStyle: "short", timeStyle: "short" }).format(
    new Date(value),
  );
}

export function timestampLabel(value) {
  const seconds = Math.max(0, Math.floor(value));
  return `${String(Math.floor(seconds / 60)).padStart(2, "0")}:${String(seconds % 60).padStart(2, "0")}`;
}

export function isEdited(createdAt, updatedAt) {
  return !!updatedAt && new Date(updatedAt).getTime() > new Date(createdAt).getTime();
}
