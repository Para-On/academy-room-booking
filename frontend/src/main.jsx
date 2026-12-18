import {createRoot} from 'react-dom/client'
import {useState, useEffect} from 'react'
import {BrowserRouter, NavLink, Routes, Route} from 'react-router-dom'
import axios from 'axios'
import {DataTable, Field} from './shared'
import {Directory, Related, Workflow} from './exercises'
import './style.css'

const api = axios.create({baseURL:'/api', timeout:10000})
const roles = {11:'Employee 11',12:'Employee 12',21:'coordinator 21',31:'Admin 31',41:'Auditor 41'}
const tabs = ['Example','Directory','Setup','Workflow']

function App() {
  const [actor,setActor] = useState(null)
  const [error,setError] = useState('')
  const [busy,setBusy] = useState(false)
  async function select(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    setActor(null)
    try {
      const {data} = await api.post('/session',{company:fields.get('company'),id:Number(fields.get('id'))})
      setActor(data)
    } catch {
      setError('Could not start a session. Check the API and database, then retry.')
    } finally { setBusy(false) }
  }

  return <main>
    <header><strong>ParaOn Academy</strong><small>RB / LOCAL LAB</small></header>
    <h1>Room Booking</h1>
    <p>Choose a fictional company and a test identity. Use one browser context per actor.</p>
    <form onSubmit={select}>
      <Field label="Company" name="company" choices={{acacia:'Acacia',bamboo:'Bamboo',cedar:'Cedar'}}/>
      <Field label="Test account" name="id" choices={roles}/>
      <button disabled={busy}>{busy ? 'Connecting…' : 'Open session'}</button>
    </form>
    {error && <p role="alert">{error}</p>}
    {actor && <>
      <p role="status">Active session · {actor.company} / {actor.role} {actor.id}</p>
      <nav>{tabs.map((tab,i)=><NavLink key={tab} to={i ? '/'+tab.toLowerCase() : '/'}>{tab}</NavLink>)}</nav>
      <Routes>
        <Route path="/" element={<Example/>}/>
        <Route path="/directory" element={<Directory api={api} actor={actor}/>}/>
        <Route path="/setup" element={<Related api={api} actor={actor}/>}/>
        <Route path="/workflow" element={<Workflow api={api} actor={actor}/>}/>
      </Routes>
    </>}
    <footer>Start with docs/LABS.md · Use synthetic data only</footer>
  </main>
}

// Complete example of loading, error, empty and success states.
function Example() {
  const [rows,setRows] = useState(null)
  const [attempt,setAttempt] = useState(0)
  const [failed,setFailed] = useState(false)
  useEffect(()=>{
    const controller = new AbortController()
    api.get('/example',{signal:controller.signal})
      .then(({data})=>setRows(data))
      .catch(err=>{if(!axios.isCancel(err)) setFailed(true)})
    return ()=>controller.abort()
  },[attempt])
  if(failed) return <button onClick={()=>{setFailed(false);setAttempt(attempt+1)}}>Retry example</button>
  if(rows===null) return <p role="status">Loading notes…</p>
  return <section><h2>Company notes</h2><DataTable rows={rows} columns={{id:'ID',title:'Note'}}/></section>
}
createRoot(document.getElementById('root')).render(<BrowserRouter><App/></BrowserRouter>)
