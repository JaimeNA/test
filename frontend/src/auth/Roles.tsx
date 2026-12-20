export const Role = {
  STUDENT: 'STUDENT',
  TUTOR: 'TUTOR',
  ADMIN: 'ADMIN',
} as const

export type RoleName = (typeof Role)[keyof typeof Role]

/** Spring-style ("ROLE_TUTOR") and bare ("TUTOR") role names both match. */
export function hasRole(roles: readonly string[], role: RoleName): boolean {
  const bare = role.replace(/^ROLE_/, '')
  return roles.some((r) => r.replace(/^ROLE_/, '') === bare)
}