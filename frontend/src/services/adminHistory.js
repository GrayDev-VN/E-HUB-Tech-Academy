// Historical demo aggregates, independent from the editable Admin preview.
const dailyOrders = [
  10, 12, 9, 16, 13, 14, 18, 12, 11, 15, 16, 20, 15, 18, 13, 14, 17, 21, 16, 19, 15, 18, 14, 20, 22,
  17, 19, 21, 16, 23, 18, 17, 24, 21, 18, 25, 17, 20, 23, 19, 21, 25, 22, 18, 24, 26, 20, 23, 28,
  22, 21, 27, 31, 26, 24, 30, 32, 27, 29, 35,
];
export const historyPreview = dailyOrders.map((orders, i) => {
  const day = new Date(Date.UTC(2026, 9, 21 + i));
  const paid = orders - 1 - (i % 3);
  const free = orders + [18, 6, 15, 8, 22, 16, 11][i % 7];
  return {
    date: day.toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit", timeZone: "UTC" }),
    orders,
    free,
    enrolled: paid + free,
    users: orders + [6, 10, 15, 4, 9][i % 5],
    net: paid * 250000 - (i % 4) * 100000,
  };
});
