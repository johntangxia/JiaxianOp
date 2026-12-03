export function formatCommunityDate(value: string) {
  const [date, time] = value.split('T');
  const [, month, day] = date.split('-').map(Number);
  return month + ' 月 ' + day + ' 日 ' + (time?.slice(0, 5) ?? '');
}

export function formatDuration(seconds: number | null) {
  if (!seconds) return '';
  return [Math.floor(seconds / 60), seconds % 60].map(value => String(value).padStart(2, '0')).join(':');
}
