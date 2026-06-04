import { notFound } from "next/navigation"
import { getDocument } from "@/app/actions/documents"
import { DocumentView } from "@/components/document-view"

export const dynamic = "force-dynamic"

export default async function DocumentPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params
  const numId = Number(id)
  if (!Number.isFinite(numId)) notFound()
  const doc = await getDocument(numId)
  if (!doc) notFound()
  return <DocumentView document={doc} />
}
