import os
import asyncio
from app.db.session import AsyncSessionLocal
from app.rag.indexer import Indexer
from app.utils.logger import logger

SAMPLES = {
    "medical_guidelines": {
        "hypertension_guidelines.txt": (
            "Hypertension clinical guidelines:\n"
            "Adult Blood Pressure Categories:\n"
            "- Normal: Systolic < 120 and Diastolic < 80 mmHg.\n"
            "- Elevated: Systolic 120-129 and Diastolic < 80 mmHg.\n"
            "- Stage 1 Hypertension: Systolic 130-139 or Diastolic 80-89 mmHg.\n"
            "- Stage 2 Hypertension: Systolic 140 or higher or Diastolic 90 mmHg or higher.\n"
            "- Hypertensive Crisis: Systolic > 180 and/or Diastolic > 120 mmHg.\n"
            "Recommendations:\n"
            "Stage 1: Lifestyle modifications, reevaluate in 3-6 months.\n"
            "Stage 2: Lifestyle changes and start BP lowering medications.\n"
        )
    },
    "lab_reference_ranges": {
        "cbc_ranges.txt": (
            "Complete Blood Count (CBC) Adult Reference Ranges:\n"
            "- Hemoglobin (Hb): Male: 13.8 - 17.2 g/dL, Female: 12.1 - 15.1 g/dL. Lower levels suggest anemia.\n"
            "- White Blood Cell (WBC): 4.5 - 11.0 x 10^9 / L. High values indicate infection or inflammation.\n"
            "- Platelets: 150 - 450 x 10^9 / L.\n"
            "- Glucose (Fasting): 70 - 99 mg/dL. High fasting blood sugar (>126 mg/dL) indicates potential diabetes.\n"
        )
    },
    "drug_interactions": {
        "warfarin_interactions.txt": (
            "Warfarin Drug Interactions Guide:\n"
            "- Warfarin + Aspirin: Increased risk of bleeding. Monitor Prothrombin Time (PT) and INR closely.\n"
            "- Warfarin + NSAIDs (e.g. Ibuprofen): High risk of gastrointestinal bleeding. Avoid combination.\n"
            "- Warfarin + Acetaminophen (Paracetamol): High doses (>2g/day) may increase INR. Limit acetaminophen intake.\n"
        )
    },
    "icd10_descriptions": {
        "icd10_cardiovascular.txt": (
            "ICD-10 Code Descriptions for Common Cardiovascular Conditions:\n"
            "- I10: Essential (primary) hypertension.\n"
            "- I25.1: Atherosclerotic heart disease of native coronary artery.\n"
            "- I50.9: Heart failure, unspecified.\n"
        )
    }
}

async def seed_knowledge_base():
    logger.info("seeding_knowledge_base_started")
    
    # 1. Determine absolute paths relative to backend root directory
    backend_dir = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
    kb_dir = os.path.join(backend_dir, "knowledge_base")
    os.makedirs(kb_dir, exist_ok=True)
    
    # 2. Write sample files if directories are empty
    for folder, files_dict in SAMPLES.items():
        folder_path = os.path.join(kb_dir, folder)
        os.makedirs(folder_path, exist_ok=True)
        
        # Check if the folder is empty
        if not os.listdir(folder_path):
            logger.info("seeding_folder_empty_creating_samples", folder=folder)
            for filename, file_content in files_dict.items():
                file_path = os.path.join(folder_path, filename)
                with open(file_path, "w", encoding="utf-8") as f:
                    f.write(file_content)
                logger.info("sample_file_created", file_path=file_path)
                
    # 3. Crawl and index files recursively using Indexer
    indexed_count = 0
    skipped_count = 0
    
    async with AsyncSessionLocal() as session:
        for root, _, files in os.walk(kb_dir):
            for file in files:
                if file.lower().endswith((".pdf", ".txt")):
                    file_path = os.path.join(root, file)
                    logger.info("indexing_file_started", file_path=file_path)
                    try:
                        res = await Indexer.ingest_file(file_path, session)
                        if res:
                            if res.get("status") == "indexed":
                                indexed_count += 1
                            elif res.get("status") == "skipped":
                                skipped_count += 1
                    except Exception as e:
                        logger.error("indexing_file_failed", file_path=file_path, error=str(e))
                        
    logger.info("seeding_knowledge_base_completed", indexed=indexed_count, skipped=skipped_count)
    print(f"\nSeeding Completed! Indexed: {indexed_count}, Skipped (Already Indexed): {skipped_count}\n")

if __name__ == "__main__":
    asyncio.run(seed_knowledge_base())
