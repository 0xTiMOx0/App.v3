import { listDocuments } from "@/app/actions/documents"
import { ArchiveView } from "@/components/archive-view"

export const dynamic = "force-dynamic"

export default async function ArchivePage() {
  const docs = await listDocuments()
  return <ArchiveView initialDocuments={docs} />
}
