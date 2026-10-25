export function formatYuan(fen: number): string {
  const negative = fen < 0;
  const yuan = Math.abs(fen) / 100;
  const formatted = yuan.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  });
  return `${negative ? '-' : ''}¥${formatted}`;
}

export function fenToYuanInput(fen: number): string {
  return (fen / 100).toFixed(2);
}

export function yuanToFen(yuan: number): number {
  return Math.round(yuan * 100);
}

export function formatDateTime(value?: string): string {
  if (!value) return '-';
  return value.replace('T', ' ').slice(0, 19);
}

export function formatFeeRate(rateBp: number): string {
  return `${(rateBp / 100).toFixed(2)}%`;
}
