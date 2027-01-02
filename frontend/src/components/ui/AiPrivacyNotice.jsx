import { ShieldAlert } from 'lucide-react'

export default function AiPrivacyNotice() {
  return (
    <aside className="ai-privacy-notice" aria-label="AI privacy notice">
      <ShieldAlert size={18} aria-hidden="true" />
      <div>
        <strong>Adult users only (18+) · Study-only AI</strong>
        <p>Use AI for academic explanations, notes and practice questions only. No unrelated requests or assistance with answers during active exams.</p>
        <p>Google’s free Gemini service may use prompts, uploaded learning content and generated responses to improve its products and train models; human reviewers may process them. Do not enter personal, sensitive or confidential information, including credentials or student records. <a href="https://ai.google.dev/gemini-api/terms" target="_blank" rel="noopener noreferrer">Gemini API terms</a>.</p>
      </div>
    </aside>
  )
}
