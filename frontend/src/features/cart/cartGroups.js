export const accessory = (item) =>
  item.parentPB != null || item.sku?.startsWith("TV-PK-");
export const available = (item) => item.quantity <= item.soLuongTon;
// Giỏ cũ có thể thiếu parentPB. Chỉ suy ra máy mua kèm khi có đúng một điện thoại.
export function groupItems(items) {
  const phones = items.filter((item) => !accessory(item));
  const groups = new Map(
    phones.map((item) => [item.maPB, { item, extras: [] }]),
  );
  for (const item of items.filter(accessory)) {
    const parent =
      item.parentPB ?? (phones.length === 1 ? phones[0].maPB : null);
    if (groups.has(parent)) groups.get(parent).extras.push(item);
    else groups.set(item.maPB, { item, extras: [] });
  }
  return [...groups.values()];
}
