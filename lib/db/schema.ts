import {
  pgTable,
  serial,
  text,
  integer,
  bigint,
  real,
  timestamp,
  jsonb,
} from "drizzle-orm/pg-core"

export const documents = pgTable("documents", {
  id: serial("id").primaryKey(),
  title: text("title").notNull(),
  fileName: text("file_name").notNull(),
  fileType: text("file_type").notNull(),
  fileSize: bigint("file_size", { mode: "number" }).notNull().default(0),
  fileDataUrl: text("file_data_url"),
  status: text("status").notNull().default("pending"),
  errorMessage: text("error_message"),
  pageCount: integer("page_count").notNull().default(0),
  wordCount: integer("word_count").notNull().default(0),
  avgConfidence: real("avg_confidence"),
  language: text("language"),
  modelUsed: text("model_used").notNull().default("mistral-ocr-latest"),
  createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
  completedAt: timestamp("completed_at", { withTimezone: true }),
})

export const documentPages = pgTable("document_pages", {
  id: serial("id").primaryKey(),
  documentId: integer("document_id").notNull(),
  pageNo: integer("page_no").notNull(),
  markdown: text("markdown").notNull().default(""),
  wordCount: integer("word_count").notNull().default(0),
  confidence: real("confidence"),
  dimensions: jsonb("dimensions"),
  createdAt: timestamp("created_at", { withTimezone: true }).notNull().defaultNow(),
})

export type DocumentRow = typeof documents.$inferSelect
export type DocumentPageRow = typeof documentPages.$inferSelect
