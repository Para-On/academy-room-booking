import {expect} from '@playwright/test'

/** Prepared login • opens a session for one company and fixture account, as the picker does. */
export async function signIn(page, company = 'acacia', account = 31) {
  await page.goto('/')
  await page.getByLabel('Company').selectOption(company)
  await page.getByLabel('Test account').selectOption(String(account))
  await page.getByRole('button', {name: 'Open session'}).click()
  await expect(page.getByText('Active session')).toContainText(`${company} /`)
}

/** Prepared fixture • a unique synthetic value per run, so reruns never collide with earlier rows. */
export function unique(prefix) {
  return `${prefix}${Date.now().toString(36).slice(-5).toUpperCase()}`
}
