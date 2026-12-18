import {expect,test} from 'vitest'
import {render,screen} from '@testing-library/react'
import {DataTable} from './shared'

test('a note can be read by its column and value',()=>{
  const table = render(<DataTable rows={[{id:1,title:'Test company'}]} columns={{title:'Note'}}/>)
  expect(screen.getByRole('columnheader').textContent).toBe('Note')
  expect(screen.getByRole('cell').textContent).toBe('Test company')
  table.rerender(<DataTable rows={[]} columns={{title:'Note'}}/>)
  expect(screen.getByText('No records yet.')).toBeTruthy()
})
