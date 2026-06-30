import { useEffect, useState } from 'react'

function App() {
  const [status, setStatus] = useState('Checking backend...')

  useEffect(() => {
    fetch('http://localhost:8080/api/health')
      .then((response) => response.json())
      .then((data) => setStatus(data.status))
      .catch(() => setStatus('Backend is offline'))
  }, [])

  return (
    <main>
      <h1>PetSaaS</h1>
      <p>{status}</p>
    </main>
  )
}

export default App