import Dialog from "./Dialog.jsx";
export default function ConfirmActionDialog({
  title,
  description,
  onConfirm,
  onClose,
  confirmLabel = "Xóa nội dung mẫu",
}) {
  return (
    <Dialog label={title} className="workspace-confirm-dialog" onClose={onClose}>
      <div className="workspace-confirm-content">
        <h2 tabIndex={-1}>{title}</h2>
        <p>{description}</p>
        <div>
          <button type="button" className="home-button home-button-secondary" onClick={onClose}>
            Giữ lại
          </button>
          <button type="button" className="home-button workspace-danger" onClick={onConfirm}>
            {confirmLabel}
          </button>
        </div>
      </div>
    </Dialog>
  );
}
