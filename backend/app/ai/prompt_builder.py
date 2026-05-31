from typing import List, Dict, Any, Optional
from app.rag.context_assembler import ContextAssembler, AssembledPrompt

class PromptBuilder:
    @staticmethod
    async def build_symptom_prompt(
        symptoms: str,
        context_chunks: List[Dict[str, Any]],
        history: str = ""
    ) -> AssembledPrompt:
        """
        Constructs a structured prompt for symptom interpretation.
        Appends strict schema details to enforce JSON-formatted output.
        """
        assembler = ContextAssembler()
        
        question = (
            f"Symptom description: {symptoms}\n\n"
            "Analyze the symptoms above and provide clinical triage. "
            "You MUST format your output as a valid JSON object matching the schema below. "
            "Do not include any normal conversation or explanations outside the JSON object.\n\n"
            "Schema:\n"
            "{\n"
            '  "summary": "Brief summary of symptoms",\n'
            '  "symptoms_extracted": [\n'
            '    {\n'
            '      "name": "symptom name",\n'
            '      "severity": "mild/moderate/severe",\n'
            '      "duration_days": 3\n'
            '    }\n'
            '  ],\n'
            '  "differential_diagnoses": [\n'
            '    {\n'
            '      "diagnosis": "suspected condition",\n'
            '      "confidence_score": 0.85,\n'
            '      "clinical_rationale": "why this diagnosis fits"\n'
            '    }\n'
            '  ],\n'
            '  "urgency_level": "low/medium/high/critical",\n'
            '  "advice": "Triage advice and next steps"\n'
            "}"
        )
        
        return await assembler.assemble(
            mode="general",
            chunks=context_chunks,
            question=question,
            history=history
        )

    @staticmethod
    async def build_lab_prompt(
        biomarkers: List[Dict[str, Any]],
        patient_info: Dict[str, Any],
        context_chunks: List[Dict[str, Any]],
        history: str = ""
    ) -> AssembledPrompt:
        """
        Constructs a structured prompt for lab report analysis.
        Uses 'lab' mode template to render profile details, biomarkers, and RAG guidelines.
        """
        assembler = ContextAssembler()
        
        question = (
            "Analyze the patient's lab report. Compare the extracted biomarker values "
            "against reference ranges and guidelines. Identify abnormal values, explain what they indicate, "
            "recommend follow-up tests or diagnostic questions, and note any critical conditions."
        )
        
        return await assembler.assemble(
            mode="lab",
            chunks=context_chunks,
            question=question,
            history=history,
            biomarkers=biomarkers,
            patient_info=patient_info
        )

    @staticmethod
    async def build_chat_prompt(
        message: str,
        history: str,
        context_chunks: List[Dict[str, Any]]
    ) -> AssembledPrompt:
        """
        Constructs a conversational health assistant prompt incorporating guidelines.
        """
        assembler = ContextAssembler()
        
        return await assembler.assemble(
            mode="general",
            chunks=context_chunks,
            question=message,
            history=history
        )
