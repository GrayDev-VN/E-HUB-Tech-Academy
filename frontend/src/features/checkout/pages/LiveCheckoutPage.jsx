import { useEffect, useState } from "react";
import Header from "@/components/layout/Header.jsx";
import Footer from "@/components/layout/Footer.jsx";
import CommercePager from "@/components/ui/CommercePager.jsx";
import { listAll, request } from "@/services/liveApi.js";
import { learningUrl } from "@/lib/routes.js";
import "../styles/CheckoutPage.css";

const formatPrice = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

export default function LiveCheckoutPage({ session, onOpenAuth, courseId, orderId }) {
  const [data, setData] = useState(null);
  const [historyPage, setHistoryPage] = useState(0);
  const [historyResult, setHistoryResult] = useState(null);
  const orders = historyResult?.items || [];
  const [refunds, setRefunds] = useState([]);
  const [error, setError] = useState("");
  const [revision, reload] = useState(0);
  const [busy, setBusy] = useState(false);
  const token = session.token;
  const learner = session.user?.role === "LEARNER";

  useEffect(() => {
    if (!learner || !token) return;
    const controller = new AbortController();
    const options = { token, signal: controller.signal };
    async function load() {
      try {
        const result = await request(orderId ? "/orders/" + orderId : "/me/cart", options);
        const [history, refundHistory] = await Promise.all([
          request("/me/orders?page=" + historyPage, options),
          orderId ? listAll("/me/refunds", options) : [],
        ]);
        if (controller.signal.aborted) return;
        setData(result);
        setHistoryResult(history);
        setRefunds(refundHistory);
      } catch (err) {
        if (!controller.signal.aborted) setError(err.message);
      }
    }
    void load();
    return () => controller.abort();
  }, [token, learner, orderId, revision, historyPage]);

  async function run(action) {
    setBusy(true);
    setError("");
    try {
      await action();
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function pay(id) {
    const payment = await request("/orders/" + id + "/payments", { token, method: "POST" });
    window.location.assign(payment.checkoutUrl);
  }

  function createOrder() {
    return run(async () => {
      const order = await request("/orders", {
        token,
        method: "POST",
        body: { courseIds: data.items.map((item) => item.courseId) },
      });
      window.location.assign("/payment/return?orderId=" + order.id);
    });
  }

  function refund(event, itemId) {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.currentTarget));
    return run(async () => {
      await request("/orders/" + orderId + "/refunds", {
        token,
        method: "POST",
        body: { ...body, orderItemIds: [itemId] },
      });
      reload((value) => value + 1);
    });
  }

  const status = { PENDING: "Chờ thanh toán", PAID: "Đã thanh toán", CANCELLED: "Đã hủy" };

  return (
    <div className="home-page checkout-page">
      <Header session={session} onOpenAuth={onOpenAuth} isCatalog />
      <main className="home-container checkout-main">
        <a href="/courses">Quay về khóa học</a>
        <h1>{orderId ? "Chi tiết đơn hàng" : "Giỏ hàng"}</h1>
        {error && <p role="alert">{error}</p>}
        {session.checking ? (
          <p role="status">Đang kiểm tra phiên…</p>
        ) : !session.user ? (
          <button
            type="button"
            className="home-button home-button-primary"
            onClick={() => onOpenAuth("login")}
          >
            Đăng nhập
          </button>
        ) : !learner ? (
          <p>Vui lòng dùng tài khoản học viên để mua khóa học.</p>
        ) : (
          <>
            {courseId && !orderId && (
              <button
                type="button"
                className="home-button home-button-primary"
                disabled={busy}
                onClick={() =>
                  run(async () => {
                    await request("/me/cart/items", { token, method: "POST", body: { courseId } });
                    reload((value) => value + 1);
                  })
                }
              >
                Thêm khóa học vào giỏ
              </button>
            )}
            {data && (
              <section className="checkout-unavailable">
                {orderId && <h2>{status[data.status] || data.status}</h2>}
                {orderId && data.status === "PENDING" && data.paymentStatus === "EXPIRED" && (
                  <p role="status">
                    Liên kết đã hết hạn. Kiểm tra trạng thái trước khi thanh toán lại.
                  </p>
                )}
                {orderId && data.status === "PENDING" && data.paymentStatus === "FAILED" && (
                  <p role="status">Lần thanh toán trước chưa thành công. Bạn có thể thử lại.</p>
                )}
                {orderId && data.status === "PENDING" && data.paymentStatus === "REVIEW" && (
                  <p role="status">
                    Đã ghi nhận giao dịch cần đối soát. Vui lòng không chuyển tiền thêm.
                  </p>
                )}
                {data.items.length === 0 && <p>Giỏ hàng trống.</p>}
                {data.items.map((item) => {
                  const existingRefund = refunds.find((row) => row.orderItemId === item.id);
                  return (
                    <div key={item.id}>
                      <p>
                        <strong>{item.title || item.courseTitle}</strong> ·{" "}
                        {formatPrice.format(item.price ?? item.unitPrice)}
                      </p>
                      {!orderId && (
                        <button
                          type="button"
                          disabled={busy}
                          onClick={() =>
                            run(async () => {
                              await request("/me/cart/items/" + item.id, {
                                token,
                                method: "DELETE",
                              });
                              reload((value) => value + 1);
                            })
                          }
                        >
                          Xóa khỏi giỏ
                        </button>
                      )}
                      {data.status === "PAID" && existingRefund?.status !== "SUCCESS" && (
                        <a href={learningUrl(item.courseId)}>Vào học</a>
                      )}
                      {existingRefund && (
                        <p>
                          Hoàn tiền ·{" "}
                          {{
                            REQUESTED: "Chờ duyệt",
                            PROCESSING: "Đang xử lý",
                            SUCCESS: "Đã hoàn tiền",
                            REJECTED: "Đã từ chối",
                            FAILED: "Thất bại",
                          }[existingRefund.status] || existingRefund.status}
                        </p>
                      )}
                      {data.status === "PAID" && !existingRefund && (
                        <details>
                          <summary>Yêu cầu hoàn tiền</summary>
                          <form onSubmit={(event) => refund(event, item.id)}>
                            <p>
                              <label>
                                Lý do <input name="reason" required maxLength={1000} />
                              </label>
                            </p>
                            <p>
                              <label>
                                Mã ngân hàng (BIN){" "}
                                <input name="bankBin" required pattern="[0-9]{6,12}" />
                              </label>
                            </p>
                            <p>
                              <label>
                                Số tài khoản{" "}
                                <input name="bankAccountNumber" required maxLength={64} />
                              </label>
                            </p>
                            <p>
                              <label>
                                Tên chủ tài khoản{" "}
                                <input name="bankAccountName" required maxLength={255} />
                              </label>
                            </p>
                            <button type="submit" disabled={busy}>
                              Gửi yêu cầu
                            </button>
                          </form>
                        </details>
                      )}
                    </div>
                  );
                })}
                <p>
                  Tổng cộng <strong>{formatPrice.format(data.total)}</strong>
                </p>
                {!orderId && data.items.length > 0 && (
                  <button
                    type="button"
                    className="home-button home-button-primary"
                    disabled={busy}
                    onClick={createOrder}
                  >
                    Tạo đơn hàng
                  </button>
                )}
                {orderId && data.status === "PENDING" && (
                  <>
                    <button
                      type="button"
                      className="home-button home-button-primary"
                      disabled={busy || data.paymentStatus === "REVIEW"}
                      onClick={() => run(() => pay(orderId))}
                    >
                      Thanh toán VietQR qua PayOS
                    </button>
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() =>
                        run(async () => {
                          setData(
                            await request("/orders/" + orderId + "/check-payment", {
                              token,
                              method: "POST",
                            }),
                          );
                          reload((value) => value + 1);
                        })
                      }
                    >
                      Kiểm tra trạng thái
                    </button>
                  </>
                )}
              </section>
            )}
            {orders.length > 0 && (
              <section>
                <h2>Đơn hàng của tôi</h2>
                <ul>
                  {orders.map((order) => (
                    <li key={order.id}>
                      <a href={"/payment/return?orderId=" + order.id}>
                        {order.items.map((item) => item.courseTitle).join(", ")} ·{" "}
                        {status[order.status]} · {formatPrice.format(order.total)}
                      </a>
                    </li>
                  ))}
                </ul>
                <CommercePager
                  result={historyResult}
                  label="Lịch sử đơn hàng"
                  onChange={setHistoryPage}
                />
              </section>
            )}
          </>
        )}
      </main>
      <Footer isCatalog />
    </div>
  );
}
