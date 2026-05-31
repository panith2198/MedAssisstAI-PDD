from fastapi import HTTPException, status

class MedAssistException(HTTPException):
    def __init__(self, detail: str, status_code: int = status.HTTP_400_BAD_REQUEST):
        super().__init__(status_code=status_code, detail=detail)

class DatabaseException(MedAssistException):
    pass

class AIException(MedAssistException):
    pass
