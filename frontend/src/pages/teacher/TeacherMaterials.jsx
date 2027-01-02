import { useAuth } from '../../context/auth-context'
import MaterialPublicationWorkspace from '../../components/material-publications/MaterialPublicationWorkspace'

export default function TeacherMaterials() {
  const { user } = useAuth()
  if (!user?.id) return <p role="status">Loading teacher account…</p>
  return <MaterialPublicationWorkspace key={user.id} mode="teacher" />
}
