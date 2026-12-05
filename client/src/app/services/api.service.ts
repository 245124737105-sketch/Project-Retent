import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Project {
  id: number;
  title: string;
  description: string;
  detectedTechnologies: string;
  architectureType: string;
  completionDate: string;
  status: string;
  createdAt: string;
  modules?: ProjectModule[];
}

export interface ProjectModule {
  id: number;
  name: string;
  moduleLayer: string;
  description: string;
  keyFiles: string;
  codeEvidence?: string;
  detectedLanguage: string;
  skills: Skill[];
}

export interface Skill {
  id: number;
  name: string;
  category: string;
  difficulty: string;
  description: string;
}

export interface SkillGap {
  id: number;
  skill: Skill;
  gapSeverity: 'HIGH' | 'MEDIUM' | 'LOW';
  retentionScore: number;
  priorityScore?: number;
  diagnosisNotes: string;
  verifiedRecovered: boolean;
}

export interface AssessmentQuestion {
  id: number;
  skill: Skill;
  title: string;
  questionType: string;
  prompt: string;
  codeSnippet?: string;
  optionsJson: string;
  userSelectedOptionIndex?: number;
  correctOptionIndex?: number;
  isCorrect?: boolean;
  explanation?: string;
}

export interface Assessment {
  id: number;
  project?: Project;
  assessmentType: 'DIAGNOSTIC' | 'REASSESSMENT';
  scorePercentage: number;
  totalQuestions: number;
  correctAnswers: number;
  status: 'PENDING' | 'IN_PROGRESS' | 'COMPLETED';
  feedback?: string;
}

export interface RecoveryPlan {
  id: number;
  title: string;
  description: string;
  status: string;
  totalExercises: number;
  completedExercises: number;
}

export interface RecoveryExercise {
  id: number;
  skill: Skill;
  title: string;
  exerciseType: string;
  instructions: string;
  starterCode: string;
  solutionCode?: string;
  userSubmission?: string;
  status: 'PENDING' | 'IN_PROGRESS' | 'COMPLETED';
  feedback?: string;
}

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  private http = inject(HttpClient);
  private baseUrl =
    typeof window !== 'undefined' && window.location.port === '4200'
      ? 'http://localhost:8080/api'
      : '/api';

  getDashboardStats(): Observable<any> {
    return this.http.get(`${this.baseUrl}/dashboard/stats`);
  }

  getProjects(): Observable<Project[]> {
    return this.http.get<Project[]>(`${this.baseUrl}/projects`);
  }

  getProject(id: number): Observable<Project> {
    return this.http.get<Project>(`${this.baseUrl}/projects/${id}`);
  }

  getProjectModules(id: number): Observable<ProjectModule[]> {
    return this.http.get<ProjectModule[]>(`${this.baseUrl}/projects/${id}/modules`);
  }

  getProjectGaps(id: number): Observable<SkillGap[]> {
    return this.http.get<SkillGap[]>(`${this.baseUrl}/projects/${id}/gaps`);
  }

  uploadProject(formData: FormData): Observable<any> {
    return this.http.post(`${this.baseUrl}/projects/upload`, formData);
  }

  startDiagnostic(projectId: number): Observable<Assessment> {
    return this.http.post<Assessment>(`${this.baseUrl}/assessments/diagnostic/${projectId}`, {});
  }

  startReassessment(projectId: number): Observable<Assessment> {
    return this.http.post<Assessment>(`${this.baseUrl}/assessments/reassessment/${projectId}`, {});
  }

  getAssessment(id: number): Observable<{ assessment: Assessment; questions: AssessmentQuestion[] }> {
    return this.http.get<{ assessment: Assessment; questions: AssessmentQuestion[] }>(`${this.baseUrl}/assessments/${id}`);
  }

  submitAssessment(id: number, answers: { [key: number]: number }): Observable<Assessment> {
    return this.http.post<Assessment>(`${this.baseUrl}/assessments/${id}/submit`, answers);
  }

  generateRecoveryPlan(projectId: number): Observable<RecoveryPlan> {
    return this.http.post<RecoveryPlan>(`${this.baseUrl}/recovery/generate/${projectId}`, {});
  }

  getRecoveryPlan(projectId: number): Observable<{ plan: RecoveryPlan; exercises: RecoveryExercise[] }> {
    return this.http.get<{ plan: RecoveryPlan; exercises: RecoveryExercise[] }>(`${this.baseUrl}/recovery/plan/${projectId}`);
  }

  submitExerciseSolution(exerciseId: number, code: string): Observable<RecoveryExercise> {
    return this.http.post<RecoveryExercise>(`${this.baseUrl}/recovery/exercise/${exerciseId}/submit`, { code });
  }
}
