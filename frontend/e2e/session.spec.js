import {test,expect} from '@playwright/test'
import {signIn} from './lab.js'

test('changing the company switches the live MySQL catalog',async ({page})=>{
  await signIn(page,'acacia',11)
  await expect(page.getByRole('cell',{name:/Acacia/})).toBeVisible()
  await signIn(page,'bamboo',11)
  await expect(page.getByRole('cell',{name:/Bamboo/})).toBeVisible()
  await expect(page.getByRole('cell',{name:/Acacia/})).toHaveCount(0)
})
