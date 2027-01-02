import { useAuth } from '../../context/auth-context'
import MaterialPublicationWorkspace from '../../components/material-publications/MaterialPublicationWorkspace'

export default function StudentMaterials() {
  const { user } = useAuth()
  if (!user?.id) return <p role="status">Loading student account…</p>
  return <MaterialPublicationWorkspace key={user.id} mode="student" />
}
