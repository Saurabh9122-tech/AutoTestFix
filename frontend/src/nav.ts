export interface NavItem {
  path: string
  label: string
}

export const NAV_ITEMS: NavItem[] = [
  { path: '/', label: '1. Dashboard' },
  { path: '/repository', label: '2. Repository input' },
  { path: '/analysis', label: '3. Repository analysis' },
  { path: '/discovery', label: '4. Test discovery' },
  { path: '/execution', label: '5. Test execution' },
  { path: '/failures', label: '6. Failure analysis' },
  { path: '/diagnosis', label: '7. AI diagnosis' },
  { path: '/patch', label: '8. Patch preview' },
  { path: '/verification', label: '9. Verification' },
]