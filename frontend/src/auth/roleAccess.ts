/**
 * Defines which ERP modules each role sees in the sidebar and dashboard.
 * Backend @PreAuthorize rules remain the source of truth for API security.
 */
const ROLE_MODULES: Record<string, string[]> = {
  ADMIN: [
    '/',
    '/construction',
    '/inventory',
    '/procurement',
    '/sales',
    '/hr',
    '/leave',
    '/assets',
    '/expenses',
    '/college',
  ],
  BUYER: ['/', '/procurement'],
  PROCUREMENT_MANAGER: ['/', '/construction', '/inventory', '/procurement'],
  INVENTORY_MANAGER: ['/', '/inventory', '/procurement'],
  WAREHOUSE_STAFF: ['/', '/inventory'],
  WAREHOUSE_RECEIVER: ['/', '/inventory', '/procurement'],
  SALES_REP: ['/', '/sales', '/inventory'],
  SALES_MANAGER: ['/', '/sales', '/inventory'],
  FINANCE_OFFICER: ['/', '/construction', '/procurement', '/sales', '/assets', '/expenses'],
  HR_ADMIN: ['/', '/hr', '/leave'],
  PAYROLL_OFFICER: ['/', '/hr'],
  ASSET_MANAGER: ['/', '/assets'],
  MANAGER: ['/', '/construction', '/leave', '/expenses'],
  EMPLOYEE: ['/', '/leave', '/expenses'],
  STUDENT: ['/', '/college'],
  FACULTY: ['/', '/college'],
  REGISTRAR: ['/', '/college'],
};

export function canAccessRoute(role: string | undefined, path: string): boolean {
  if (!role) return path === '/';
  const allowed = ROLE_MODULES[role.toUpperCase()];
  if (!allowed) return path === '/';
  return allowed.includes(path);
}
