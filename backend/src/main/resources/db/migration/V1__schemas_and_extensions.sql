-- One schema per module, so each can move to its own database/service later.
CREATE EXTENSION IF NOT EXISTS vector;   -- pgvector (available on Neon and the pgvector Docker image)

CREATE SCHEMA IF NOT EXISTS identity;
CREATE SCHEMA IF NOT EXISTS directory;
CREATE SCHEMA IF NOT EXISTS reviews;
CREATE SCHEMA IF NOT EXISTS assistant;
CREATE SCHEMA IF NOT EXISTS webdev;
CREATE SCHEMA IF NOT EXISTS requests;
CREATE SCHEMA IF NOT EXISTS notifications;
