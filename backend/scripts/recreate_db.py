import asyncio
from sqlalchemy.ext.asyncio import create_async_engine
from sqlalchemy import text
from app.config import settings

async def recreate_database():
    db_url = settings.DATABASE_URL
    # Parse server connection URL and target database name
    # e.g., mysql+aiomysql://root@localhost/medassist_db -> mysql+aiomysql://root@localhost/
    parts = db_url.rsplit("/", 1)
    server_url = parts[0] + "/"
    db_name = parts[1]
    
    print(f"Connecting to MySQL server at: {server_url}")
    print(f"Target database to recreate: {db_name}")

    # Use AUTOCOMMIT isolation level for administrative DDL statements
    engine = create_async_engine(server_url, isolation_level="AUTOCOMMIT")
    
    async with engine.connect() as conn:
        await conn.execute(text(f"DROP DATABASE IF EXISTS {db_name}"))
        print(f"Database '{db_name}' dropped successfully.")
        
        await conn.execute(text(f"CREATE DATABASE {db_name} CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"))
        print(f"Database '{db_name}' created successfully with utf8mb4 charset.")
    
    await engine.dispose()
    print("Database recreation completed successfully!")

if __name__ == "__main__":
    asyncio.run(recreate_database())
