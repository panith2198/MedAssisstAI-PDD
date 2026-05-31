from enum import Enum

class UserRole(str, Enum):
    USER = "user"
    DOCTOR = "doctor"
    ADMIN = "admin"

class BiomarkerCategory(str, Enum):
    HEMATOLOGY = "Hematology"
    BIOCHEMISTRY = "Biochemistry"
    ENDOCRINOLOGY = "Endocrinology"
    IMMUNOLOGY = "Immunology"
