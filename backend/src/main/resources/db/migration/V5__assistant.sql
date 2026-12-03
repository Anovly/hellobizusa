-- RAG store used by Spring AI PgVectorStore (schema-name: assistant, table-name: business_knowledge).
-- Created here (initialize-schema=false) so Flyway owns every table. 1536 = OpenAI text-embedding-3-small.
CREATE TABLE assistant.business_knowledge (
    id         uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    content    text,
    metadata   json,
    embedding  vector(1536)
);
CREATE INDEX business_knowledge_embedding ON assistant.business_knowledge USING hnsw (embedding vector_cosine_ops);
