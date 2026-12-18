import {test,expect} from '@playwright/test'

test('changing the company switches the live MySQL catalog',async ({page})=>{
  await page.goto('/')
  const open = page.getByRole('button',{name:'Open session'})
  await open.click()
  await expect(page.getByRole('cell',{name:/Acacia/})).toBeVisible()
  await page.getByLabel('Company').selectOption('bamboo')
  await open.click()
  await expect(page.getByRole('cell',{name:/Bamboo/})).toBeVisible()
  await expect(page.getByRole('cell',{name:/Acacia/})).toHaveCount(0)
})
