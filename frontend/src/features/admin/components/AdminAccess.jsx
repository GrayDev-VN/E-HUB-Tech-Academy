import LoadingScreen from "@/components/ui/LoadingScreen.jsx";

export default function AdminAccess({ session, onOpenAuth, children }) {
  if (session.checking) return <LoadingScreen />;
  if (session.user?.role === "ADMIN") return children;
  return (
    <main className="home-page">
      <div className="home-container" style={{ paddingBlock: 48 }}>
        <h1>Khu vực quản trị</h1>
        {session.error ? (
          <>
            <p role="alert">{session.error}</p>
            <button className="home-button home-button-primary" onClick={session.retry}>
              Kiểm tra lại phiên
            </button>
          </>
        ) : session.user ? (
          <p role="alert">Tài khoản này không có quyền quản trị.</p>
        ) : (
          <>
            <p>Đăng nhập bằng tài khoản Admin để tiếp tục.</p>
            <button className="home-button home-button-primary" onClick={() => onOpenAuth("login")}>
              Đăng nhập
            </button>
          </>
        )}
        <p>
          <a href="/">Về trang chủ</a>
        </p>
      </div>
    </main>
  );
}
