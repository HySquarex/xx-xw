import { normalizeId, getIdFromRoute, isValidId, safeUrlId } from '../idHelper'

describe('ID Helper Functions', () => {
  describe('normalizeId', () => {
    test('should convert number to string', () => {
      expect(normalizeId(123)).toBe('123')
      expect(normalizeId(9007199254740991)).toBe('9007199254740991')
    })

    test('should handle BigInt input', () => {
      expect(normalizeId(123n)).toBe('123')
      expect(normalizeId(9007199254740992n)).toBe('9007199254740992')
    })

    test('should handle string input', () => {
      expect(normalizeId('123')).toBe('123')
      expect(normalizeId('abc')).toBe('abc')
    })

    test('should handle null/undefined', () => {
      expect(normalizeId(null)).toBeNull()
      expect(normalizeId(undefined)).toBeNull()
    })

    test('should handle edge cases', () => {
      expect(normalizeId(0)).toBe('0')
      expect(normalizeId('')).toBe('')
      expect(normalizeId(false)).toBe('false')
    })
  })

  describe('getIdFromRoute', () => {
    test('should extract id from route params', () => {
      const route = { params: { id: '123' } }
      expect(getIdFromRoute(route)).toBe('123')
    })

    test('should handle numeric id in route', () => {
      const route = { params: { id: 123 } }
      expect(getIdFromRoute(route)).toBe('123')
    })

    test('should handle missing id', () => {
      const route = { params: {} }
      expect(getIdFromRoute(route)).toBeNull()
    })
  })

  describe('isValidId', () => {
    test('should validate valid ids', () => {
      expect(isValidId('123')).toBe(true)
      expect(isValidId('abc')).toBe(true)
      expect(isValidId(123)).toBe(true)
    })

    test('should reject invalid ids', () => {
      expect(isValidId(null)).toBe(false)
      expect(isValidId(undefined)).toBe(false)
      expect(isValidId('')).toBe(false)
      expect(isValidId('null')).toBe(false)
      expect(isValidId('undefined')).toBe(false)
      expect(isValidId(0)).toBe(false)
    })
  })

  describe('safeUrlId', () => {
    test('should return valid url id', () => {
      expect(safeUrlId('123')).toBe('123')
      expect(safeUrlId(123)).toBe('123')
      expect(safeUrlId(9007199254740992n)).toBe('9007199254740992')
    })

    test('should throw error for invalid id', () => {
      expect(() => safeUrlId(null)).toThrow('Invalid ID for URL')
      expect(() => safeUrlId('')).toThrow('Invalid ID for URL')
    })
  })
})