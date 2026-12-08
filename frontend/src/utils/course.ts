/**
 * B 站多 P 视频通过 `p` 查询参数定位到具体分 P（从 1 开始）。
 * 课程种子数据中的链接可能不带 `p`，这里统一补齐，避免每次都从第 1 集开始。
 */
export function withBilibiliPage(
  url: string | null | undefined,
  page: number | null | undefined,
): string {
  if (!url) return ''
  if (!page || page < 1) return url
  try {
    const parsed = new URL(url)
    parsed.searchParams.set('p', String(page))
    return parsed.toString()
  } catch {
    const separator = url.includes('?') ? '&' : '?'
    return `${url}${separator}p=${page}`
  }
}

const EXTERNAL_COVER_HOSTS = ['hdslb.com', 'bilibili.com', 'biliimg.com']

function isExternalCoverHost(host: string): boolean {
  const normalized = host.toLowerCase()
  return EXTERNAL_COVER_HOSTS.some(
    (suffix) => normalized === suffix || normalized.endsWith(`.${suffix}`),
  )
}

/**
 * B 站 CDN 会校验 Referer，浏览器直连封面会被 403。
 * 外部封面统一走后端代理，接口只放行 B 站图片域名。
 */
export function coverProxyUrl(url: string | null | undefined): string {
  if (!url) return ''
  if (!/^https?:\/\//i.test(url)) return url
  try {
    const parsed = new URL(url)
    if (!isExternalCoverHost(parsed.hostname)) return url
    return `/api/v1/course-covers/external?url=${encodeURIComponent(url)}`
  } catch {
    return url
  }
}

/** 统一描述“看到第 N 集 / 共 M P”，没有记录时返回空字符串。 */
export function episodeLabel(
  page: number | null | undefined,
  total: number | null | undefined,
): string {
  if (!page || page < 1) return ''
  return total && total > 0 ? `看到第 ${page} / ${total} 集` : `看到第 ${page} 集`
}