export function localPhotoSrc(value: unknown): string | undefined {
  if (typeof value !== 'string') return undefined
  const path = value.trim()
  const storedFile = path.match(
    /^(?:https?:\/\/[^/?#]+)?\/?(?:api\/)?train_operate_file\/([^?#]+)$/i,
  )
  if (storedFile) return '/api/train_operate_file/' + storedFile[1]

  const legacyObject = path.match(
    /^https?:\/\/train-operate\.oss-cn-shanghai\.aliyuncs\.com\/([^?#]+)/i,
  )
  if (legacyObject) return '/api/train_operate_file/' + legacyObject[1]

  const datedFile = path.match(/^\/?(\d{4}\/\d{2}\/\d{2}\/[^?#]+)$/)
  if (datedFile) return '/api/train_operate_file/' + datedFile[1]

  return /^\/(?![/\\])/.test(path) ? path : undefined
}
