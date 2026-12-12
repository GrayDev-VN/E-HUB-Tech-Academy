export function validatePost(values, topics, tags) {
  const errors = {};
  if (values.title.trim().length < 10 || values.title.trim().length > 180)
    errors.title = "Tiêu đề cần từ 10 đến 180 ký tự.";
  if (!topics.some((t) => t.id === values.topicId)) errors.topicId = "Chọn một chuyên mục phù hợp.";
  if (values.content.trim().length < 30 || values.content.trim().length > 20000)
    errors.content = "Nội dung cần từ 30 đến 20.000 ký tự.";
  if (values.tagIds.length > 5 || values.tagIds.some((id) => !tags.some((t) => t.id === id)))
    errors.tagIds = "Chọn tối đa 5 thẻ có sẵn.";
  return errors;
}

export function toPostPayload(values) {
  return {
    title: values.title.trim(),
    content: values.content.trim(),
    topicId: values.topicId,
    tagIds: [...new Set(values.tagIds)],
  };
}
