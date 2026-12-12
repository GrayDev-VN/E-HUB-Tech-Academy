export function replyParent(replies, parentId) {
  if (!parentId) return null;
  const parent = replies.find((r) => r.id === parentId);
  return parent ? parent.parentId || parent.id : null;
}

export function removeReplyBranch(replies, id) {
  return replies.filter((r) => r.id !== id && r.parentId !== id);
}
