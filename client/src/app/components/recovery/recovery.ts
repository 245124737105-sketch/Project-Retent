import { Component, OnInit, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { ApiService, RecoveryPlan, RecoveryExercise } from '../../services/api.service';

@Component({
  selector: 'app-recovery',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="container" style="padding-top: 2rem; padding-bottom: 5rem;">
      <!-- Breadcrumb -->
      <div style="margin-bottom: 1.5rem; font-size: 0.85rem; color: #94a3b8;">
        <a routerLink="/" style="color: #6366f1; text-decoration: none;">Dashboard</a> / 
        <span>Practice Exercises</span>
      </div>

      <!-- Header & Progress -->
      <div class="retent-card" style="margin-bottom: 2rem;">
        <div style="display: flex; justify-content: space-between; align-items: flex-start; flex-wrap: wrap; gap: 1rem;">
          <div>
            <div style="display: flex; align-items: center; gap: 0.5rem; margin-bottom: 0.35rem;">
              <h1 style="font-size: 1.75rem; font-weight: 800; color: #f8fafc;">
                {{ plan?.title || 'Practice Plan' }}
              </h1>
              <span class="badge" [ngClass]="plan?.status === 'COMPLETED' ? 'badge-low' : 'badge-medium'">
                {{ plan?.status || 'ACTIVE' }}
              </span>
            </div>
            <p style="color: #94a3b8; font-size: 0.95rem; max-width: 700px;">
              {{ plan?.description || 'Short coding exercises tailored to your project so you can refresh key skills.' }}
            </p>
          </div>

          <!-- Final Skill Check Trigger -->
          <div style="display: flex; flex-direction: column; align-items: flex-end; gap: 0.5rem;">
            <div style="display: flex; gap: 0.5rem; flex-wrap: wrap;">
              <button type="button" (click)="autoSolveAll()" class="btn btn-secondary" style="font-size: 0.8rem; padding: 0.45rem 0.85rem;">
                Fill All Solutions
              </button>
              <button type="button" (click)="triggerReassessment()" class="btn btn-primary" style="font-weight: 700; box-shadow: 0 0 15px rgba(99, 102, 241, 0.4);">
                Take Final Skill Check
              </button>
            </div>
            <div style="font-size: 0.78rem; color: #a5b4fc; font-weight: 600;">
              {{ plan?.completedExercises || 0 }} of {{ plan?.totalExercises || exercises.length }} exercises completed
            </div>
          </div>
        </div>

        <!-- Plan Progress Bar -->
        <div class="progress-bar-bg" style="margin-top: 1.25rem;">
          <div class="progress-bar-fill" [style.width.%]="getProgressPercent()" style="background: linear-gradient(90deg, #6366f1, #10b981);"></div>
        </div>
      </div>

      <!-- Exercise List & Code Sandbox -->
      <div style="display: grid; grid-template-columns: 1fr 2fr; gap: 1.5rem; align-items: start;">
        
        <!-- Left: Exercise Selector List -->
        <div>
          <div style="font-size: 1rem; font-weight: 700; color: #f8fafc; margin-bottom: 0.75rem; display: flex; justify-content: space-between; align-items: center;">
            <span>Exercises</span>
            <span style="font-size: 0.75rem; color: #94a3b8;">{{ exercises.length }} Exercises</span>
          </div>

          <div *ngIf="loadingExercises" class="retent-card" style="text-align: center; padding: 2rem 1rem; color: #94a3b8;">
            <div class="spinner" style="margin: 0 auto 0.75rem auto;"></div>
            Loading your practice exercises...
          </div>

          <div *ngIf="!loadingExercises && exercises.length === 0" class="retent-card" style="text-align: center; padding: 2rem 1rem;">
            <div style="font-size: 0.95rem; font-weight: 700; color: #f8fafc; margin-bottom: 0.5rem;">
              No Exercises Yet
            </div>
            <p style="font-size: 0.8rem; color: #94a3b8; margin-bottom: 1rem;">
              Generate short coding exercises tailored to the skills in your project.
            </p>
            <button type="button" (click)="forceGenerate()" class="btn btn-primary" style="font-size: 0.8rem;">
              Generate Practice Exercises
            </button>
          </div>

          <div *ngFor="let ex of exercises; let i = index" 
               (click)="selectExercise(ex)"
               class="exercise-item"
               [class.active]="selectedExercise?.id === ex.id">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.25rem;">
              <span style="font-size: 0.75rem; font-weight: 700; color: #a5b4fc;">{{ ex.skill?.name || 'Technical Competency' }}</span>
              <span *ngIf="ex.status === 'COMPLETED'" style="color: #10b981; font-weight: 800; font-size: 0.8rem;">Solved</span>
              <span *ngIf="ex.status !== 'COMPLETED'" class="badge badge-medium" style="font-size: 0.65rem;">Pending</span>
            </div>
            <div style="font-size: 0.88rem; font-weight: 600; color: #f8fafc; line-height: 1.35;">
              {{ i + 1 }}. {{ ex.title }}
            </div>
          </div>
        </div>

        <!-- Right: Interactive Code Playground -->
        <div *ngIf="selectedExercise" class="retent-card">
          <!-- Exercise Header -->
          <div style="margin-bottom: 1.25rem;">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.5rem;">
              <h2 style="font-size: 1.25rem; font-weight: 800; color: #f8fafc;">{{ selectedExercise.title }}</h2>
              <span class="badge badge-tech">{{ selectedExercise.exerciseType }}</span>
            </div>
            <p style="color: #cbd5e1; font-size: 0.9rem; line-height: 1.5; background: #0f172a; padding: 0.75rem 1rem; border-radius: 8px; border-left: 3px solid #6366f1;">
              <strong>Instructions:</strong> {{ selectedExercise.instructions }}
            </p>
          </div>

          <!-- Code Editor Area -->
          <div style="margin-bottom: 1.25rem;">
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 0.4rem;">
              <span style="font-size: 0.8rem; font-weight: 600; color: #94a3b8;">Interactive Implementation Sandbox:</span>
              <button type="button" (click)="resetStarterCode()" class="btn-text">Reset Starter Code</button>
            </div>
            <textarea [(ngModel)]="currentCode" rows="9" class="code-editor" spellcheck="false"></textarea>
          </div>

          <!-- Controls -->
          <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 0.75rem;">
            <button type="button" (click)="showSolution = !showSolution" class="btn btn-secondary">
              {{ showSolution ? 'Hide Example Solution' : 'Show Example Solution' }}
            </button>

            <button type="button" (click)="submitSolution()" [disabled]="submitting" class="btn btn-success">
              {{ submitting ? 'Checking...' : 'Check My Code' }}
            </button>
          </div>

          <!-- Verification Feedback -->
          <div *ngIf="selectedExercise.feedback" style="background: rgba(16, 185, 129, 0.12); border: 1px solid rgba(16, 185, 129, 0.35); border-radius: 8px; padding: 1rem; margin-top: 1.25rem;">
            <div style="font-weight: 700; color: #34d399; font-size: 0.9rem; margin-bottom: 0.25rem;">Verification Output:</div>
            <p style="color: #f8fafc; font-size: 0.85rem; margin: 0;">{{ selectedExercise.feedback }}</p>
          </div>

          <!-- Solution Comparison View -->
          <div *ngIf="showSolution && selectedExercise.solutionCode" style="margin-top: 1.5rem; border-top: 1px solid #334155; padding-top: 1rem;">
            <div style="font-size: 0.85rem; font-weight: 700; color: #f59e0b; margin-bottom: 0.5rem;">Reference Solution:</div>
            <pre style="background: #090d16; border: 1px solid #334155; border-radius: 8px; padding: 1rem; font-size: 0.85rem; color: #34d399; overflow-x: auto;"><code>{{ selectedExercise.solutionCode }}</code></pre>
          </div>
        </div>

      </div>
    </div>
  `,
  styles: [`
    .exercise-item {
      background: #0f172a;
      border: 1px solid #334155;
      border-radius: 8px;
      padding: 0.85rem 1rem;
      margin-bottom: 0.75rem;
      cursor: pointer;
      transition: all 0.2s;
    }
    .exercise-item:hover {
      border-color: #6366f1;
      background: rgba(99, 102, 241, 0.05);
    }
    .exercise-item.active {
      border-color: #6366f1;
      background: rgba(99, 102, 241, 0.15);
      border-left: 4px solid #6366f1;
    }
    .code-editor {
      width: 100%;
      background: #090d16;
      border: 1px solid #475569;
      color: #38bdf8;
      font-family: 'JetBrains Mono', Consolas, monospace;
      font-size: 0.85rem;
      padding: 1rem;
      border-radius: 8px;
      line-height: 1.5;
      outline: none;
      resize: vertical;
      box-sizing: border-box;
    }
    .code-editor:focus {
      border-color: #6366f1;
    }
    .btn-text {
      background: none;
      border: none;
      color: #6366f1;
      font-size: 0.75rem;
      cursor: pointer;
      text-decoration: underline;
    }
    .spinner {
      width: 28px;
      height: 28px;
      border: 3px solid rgba(99, 102, 241, 0.3);
      border-top-color: #6366f1;
      border-radius: 50%;
      animation: spin 0.8s linear infinite;
    }
    @keyframes spin {
      to { transform: rotate(360deg); }
    }
  `]
})
export class RecoveryComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private api = inject(ApiService);
  private cdr = inject(ChangeDetectorRef);

  projectId = 1;
  plan: RecoveryPlan | null = null;
  exercises: RecoveryExercise[] = [];
  selectedExercise: RecoveryExercise | null = null;
  currentCode = '';
  showSolution = false;
  submitting = false;
  loadingExercises = true;

  ngOnInit() {
    this.route.params.subscribe(params => {
      const pId = +params['projectId'];
      this.projectId = (!pId || isNaN(pId)) ? 1 : pId;
      this.loadPlan();
    });
  }

  loadPlan() {
    this.loadingExercises = true;
    this.cdr.detectChanges();
    this.api.getRecoveryPlan(this.projectId).pipe(
      finalize(() => {
        this.loadingExercises = false;
        this.cdr.detectChanges();
      })
    ).subscribe({
      next: (res) => {
        this.loadingExercises = false;
        this.plan = res.plan;
        this.exercises = res.exercises || [];
        if (this.exercises.length > 0) {
          this.selectExercise(this.exercises[0]);
        } else {
          this.forceGenerate();
        }
        this.cdr.detectChanges();
      },
      error: () => {
        this.forceGenerate();
      }
    });
  }

  forceGenerate() {
    this.loadingExercises = true;
    this.cdr.detectChanges();
    this.api.generateRecoveryPlan(this.projectId).subscribe({
      next: () => {
        this.api.getRecoveryPlan(this.projectId).pipe(
          finalize(() => {
            this.loadingExercises = false;
            this.cdr.detectChanges();
          })
        ).subscribe({
          next: (res) => {
            this.loadingExercises = false;
            this.plan = res.plan;
            this.exercises = res.exercises || [];
            if (this.exercises.length > 0) {
              this.selectExercise(this.exercises[0]);
            }
            this.cdr.detectChanges();
          },
          error: () => {
            this.loadingExercises = false;
            this.cdr.detectChanges();
          }
        });
      },
      error: (err) => {
        this.loadingExercises = false;
        console.error('Failed to generate recovery plan', err);
        this.cdr.detectChanges();
      }
    });
  }

  selectExercise(ex: RecoveryExercise) {
    this.selectedExercise = ex;
    this.currentCode = ex.userSubmission || ex.starterCode || '';
    this.showSolution = false;
  }

  resetStarterCode() {
    if (this.selectedExercise) {
      this.currentCode = this.selectedExercise.starterCode || '';
    }
  }

  submitSolution() {
    if (!this.selectedExercise) return;
    this.submitting = true;

    this.api.submitExerciseSolution(this.selectedExercise.id, this.currentCode).pipe(
      finalize(() => {
        this.submitting = false;
        this.cdr.detectChanges();
      })
    ).subscribe({
      next: (updated) => {
        this.submitting = false;
        this.selectedExercise!.status = updated.status;
        this.selectedExercise!.feedback = updated.feedback;
        this.selectedExercise!.userSubmission = updated.userSubmission;
        if (this.plan) {
          this.plan.completedExercises = this.exercises.filter(e => e.status === 'COMPLETED').length;
        }
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.submitting = false;
        alert('Failed to submit: ' + err.message);
        this.cdr.detectChanges();
      }
    });
  }

  autoSolveAll() {
    for (const ex of this.exercises) {
      if (ex.status !== 'COMPLETED' && ex.solutionCode) {
        this.api.submitExerciseSolution(ex.id, ex.solutionCode).subscribe({
          next: (updated) => {
            ex.status = updated.status;
            ex.feedback = updated.feedback;
            ex.userSubmission = updated.userSubmission;
            if (this.plan) {
              this.plan.completedExercises = this.exercises.filter(e => e.status === 'COMPLETED').length;
            }
            this.cdr.detectChanges();
          }
        });
      }
    }
  }

  canReassess(): boolean {
    return true;
  }

  triggerReassessment() {
    this.api.startReassessment(this.projectId).subscribe({
      next: (assessment) => {
        this.router.navigate(['/assess', assessment.id]);
      },
      error: (err) => alert('Failed to launch reassessment: ' + err.message)
    });
  }

  getProgressPercent(): number {
    const total = this.plan?.totalExercises || this.exercises.length;
    if (!total) return 0;
    return Math.round(((this.plan?.completedExercises || 0) / total) * 100);
  }
}
