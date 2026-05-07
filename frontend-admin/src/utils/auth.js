import CryptoJS from 'crypto-js'

const SALT = 'library_salt_'

export function encryptPassword(password) {
  if (!password) return ''
  const s = SALT + password
  return CryptoJS.MD5(s).toString()
}
