import { spawn, spawnSync } from 'node:child_process'
import { createHash, randomBytes } from 'node:crypto'
import { existsSync } from 'node:fs'
import { createConnection, createServer } from 'node:net'
import { join, resolve } from 'node:path'

const root = resolve(import.meta.dirname, '..')
const checkout = createHash('sha256').update(root.toLowerCase()).digest('hex')
const commands = { backend: 'mvn.cmd spring-boot:run', frontend: 'npm.cmd run dev' }

function pipeName(service) {
  return `\\\\.\\pipe\\skillnex-${checkout}-${service}`
}

function stop(service) {
  const socket = createConnection(pipeName(service))
  socket.setEncoding('utf8')
  let failure = ''
  socket.on('data', message => {
    failure += message
  })
  socket.on('end', () => {
    if (failure) {
      console.error(failure)
      process.exitCode = 1
    } else {
      console.log(`Stopped Skillnex ${service}.`)
    }
  })
  socket.on('error', error => {
    if (error.code === 'ENOENT') {
      console.log(`Skillnex ${service} is already stopped.`)
    } else {
      console.error(error.message)
      process.exitCode = 1
    }
  })
}

function start(service) {
  const envFile = join(root, '.env')
  if (existsSync(envFile)) process.loadEnvFile(envFile)
  if (service === 'backend' && !process.env.JWT_SECRET) {
    process.env.JWT_SECRET = randomBytes(48).toString('hex')
  }
  process.env.VITE_API_BASE_URL ||= `http://localhost:${process.env.PORT || 8080}`
  process.env.VITE_API_URL ||= process.env.VITE_API_BASE_URL

  let child
  let stopping = false
  const server = createServer(socket => {
    if (!stopping) {
      const result = spawnSync('taskkill.exe', ['/pid', String(child.pid), '/t', '/f'])
      stopping = result.status === 0
    }
    socket.end(stopping ? '' : `Failed to stop Skillnex ${service}.`)
  })
  server.on('error', error => {
    if (error.code === 'EADDRINUSE') {
      console.log(`Skillnex ${service} is already running.`)
    } else {
      console.error(error.message)
      process.exitCode = 1
    }
  })
  server.listen(pipeName(service), () => {
    child = spawn(process.env.ComSpec || 'cmd.exe', ['/d', '/c', commands[service]], {
      cwd: join(root, service),
      stdio: 'inherit',
    })
    child.on('error', error => console.error(error.message))
    child.on('close', code => {
      server.close()
      process.exitCode = stopping ? 0 : (code ?? 1)
    })
  })
}

if (process.argv[2] === 'stop') {
  for (const service of Object.keys(commands)) stop(service)
} else {
  start(process.argv[2])
}
