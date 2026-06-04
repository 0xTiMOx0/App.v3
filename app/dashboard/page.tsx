import { getDashboardStats, listDocuments } from "@/app/actions/documents"
import { DashboardView } from "@/components/dashboard-view"

export const dynamic = "force-dynamic"

export default async function DashboardPage() {
  const [stats, docs] = await Promise.all([getDashboardStats(), listDocuments()])
  return <DashboardView stats={stats} documents={docs.slice(0, 6)} />
}
