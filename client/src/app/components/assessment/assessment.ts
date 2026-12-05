import { Component, OnInit, OnDestroy, HostListener, inject, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { ApiService, Assessment, AssessmentQuestion } from '../../services/api.service';

@Component({
  selector: 'app-assessment',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="container" style="max-width: 860px; padding-top: 2rem; padding-bottom: 5rem;">

      <!-- Top Header Bar -->
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1.25rem;">
        <div>
          <span class="badge" [ngClass]="assessment?.assessmentType === 'REASSESSMENT' ? 'badge-low' : 'badge-tech'">
            {{ assessment?.assessmentType === 'REASSESSMENT' ? 'FINAL SKILL CHECK' : 'PROJECT SKILL CHECK' }}
          </span>
          <h1 style="font-size: 1.6rem; font-weight: 800; color: #f8fafc; margin-top: 0.35rem;">
            Project Skill Check
          </h1>
        </div>

        <div style="text-align: right;">
          <div style="font-size: 1.15rem; font-weight: 800; color: #38bdf8; font-family: monospace;">
            {{ timerDisplay }}
          </div>
          <div style="font-size: 0.72rem; color: #64748b;">elapsed time</div>
        </div>
      </div>

      <!-- Loading State -->
      <div *ngIf="loading" class="retent-card" style="text-align: center; padding: 3rem 1.5rem; color: #94a3b8;">
        <div class="spinner" style="margin: 0 auto 1rem auto;"></div>
        Loading your skill check questions...
      </div>

      <!-- No Projects Error State -->
      <div *ngIf="!loading && noProjectsError" class="retent-card" style="text-align: center; padding: 3rem 1.5rem;">
        <h2 style="font-size: 1.35rem; font-weight: 800; color: #f8fafc; margin-bottom: 0.5rem;">
          No Projects Found
        </h2>
        <p style="color: #94a3b8; font-size: 0.9rem; max-width: 480px; margin: 0 auto 1.5rem auto;">
          Upload a project ZIP first to generate a quiz tailored to your code.
        </p>
        <a routerLink="/upload" class="btn btn-primary" style="padding: 0.75rem 1.75rem;">
          + Upload Project (.ZIP)
        </a>
      </div>

      <!-- Empty / Fallback State -->
      <div *ngIf="!loading && !noProjectsError && questions.length === 0" class="retent-card" style="text-align: center; padding: 3rem 1.5rem;">
        <h2 style="font-size: 1.35rem; font-weight: 800; color: #f8fafc; margin-bottom: 0.5rem;">
          Ready for Your Skill Check
        </h2>
        <p style="color: #94a3b8; font-size: 0.9rem; max-width: 480px; margin: 0 auto 1.5rem auto;">
          Take a quick 10-question quiz tailored to the code and tools used in your project.
        </p>
        <button type="button" (click)="generateFresh()" class="btn btn-primary" style="padding: 0.75rem 1.75rem;">
          Start Skill Check
        </button>
      </div>

      <!-- Progress bar -->
      <div *ngIf="!loading && questions.length > 0 && !completed" style="margin-bottom: 1rem;">
        <div style="display: flex; justify-content: space-between; font-size: 0.78rem; color: #94a3b8; margin-bottom: 0.4rem;">
          <span>Progress</span>
          <span style="font-weight: 600; color: #a5b4fc;">{{ answeredCount }} of {{ questions.length }} answered</span>
        </div>
        <div style="background: #1e293b; border-radius: 999px; height: 7px; overflow: hidden; border: 1px solid #334155;">
          <div [style.width.%]="(answeredCount / questions.length) * 100"
               style="height: 100%; background: linear-gradient(90deg, #4f46e5, #06b6d4); transition: width 0.3s ease-in-out;"></div>
        </div>
      </div>

      <!-- Question Navigator Dots -->
      <div *ngIf="!loading && questions.length > 0 && !completed" style="display: flex; gap: 0.5rem; flex-wrap: wrap; margin-bottom: 1.5rem;">
        <button *ngFor="let q of questions; let i = index"
                type="button"
                (click)="currentIndex = i"
                [style.background]="i === currentIndex ? '#06b6d4' : answers[q.id] !== undefined ? '#6366f1' : '#1e293b'"
                [style.border]="i === currentIndex ? '2px solid #38bdf8' : '1px solid #475569'"
                style="width: 32px; height: 32px; border-radius: 8px; cursor: pointer; font-size: 0.75rem; font-weight: 700; color: white; transition: all 0.2s;">
          {{ i + 1 }}
        </button>
      </div>

      <!-- IN-PROGRESS STATE: Question Card -->
      <div *ngIf="!loading && !completed && currentQuestion" class="retent-card" style="margin-bottom: 1.5rem;">

        <!-- Question Meta Header -->
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 1rem; border-bottom: 1px solid #334155; padding-bottom: 0.75rem;">
          <div>
            <span style="font-size: 0.78rem; font-weight: 700; color: #a5b4fc; text-transform: uppercase; letter-spacing: 0.05em;">
              Target Skill: {{ currentQuestion.skill?.name || 'Software Engineering' }}
            </span>
          </div>
          <span class="badge badge-medium">{{ currentQuestion.questionType }}</span>
        </div>

        <!-- Question Prompt -->
        <h2 style="font-size: 1.15rem; font-weight: 700; color: #f8fafc; line-height: 1.45; margin-bottom: 1rem;">
          {{ currentQuestion.prompt }}
        </h2>

        <!-- Code Snippet (if available) -->
        <div *ngIf="currentQuestion.codeSnippet" style="background: #090d16; border: 1px solid #334155; border-radius: 8px; padding: 1rem; margin-bottom: 1.5rem; overflow-x: auto;">
          <div style="font-size: 0.7rem; color: #64748b; margin-bottom: 0.5rem; font-family: monospace;">CODE INSPECTION SNIPPET</div>
          <pre style="margin: 0; color: #38bdf8; font-size: 0.85rem; font-family: 'JetBrains Mono', Consolas, monospace; line-height: 1.5;"><code>{{ currentQuestion.codeSnippet }}</code></pre>
        </div>

        <!-- Options List -->
        <div style="display: flex; flex-direction: column; gap: 0.75rem; margin-bottom: 1.5rem;">
          <button *ngFor="let option of parseOptions(currentQuestion.optionsJson); let i = index"
                  type="button"
                  (click)="selectOption(i)"
                  class="option-card"
                  [class.selected]="answers[currentQuestion.id] === i">
            <div class="option-indicator">{{ getOptionLetter(i) }}</div>
            <div style="font-size: 0.9rem; line-height: 1.4; color: #f8fafc; text-align: left;">{{ option }}</div>
          </button>
        </div>

        <!-- Keyboard Shortcut Hint -->
        <div style="font-size: 0.75rem; color: #64748b; text-align: center; margin-bottom: 1.25rem;">
          Shortcut: press <kbd class="key-kbd">1</kbd> - <kbd class="key-kbd">4</kbd> to select &nbsp;|&nbsp;
          <kbd class="key-kbd">Left</kbd> <kbd class="key-kbd">Right</kbd> to navigate
        </div>

        <!-- Navigation Buttons -->
        <div style="display: flex; justify-content: space-between; align-items: center; border-top: 1px solid #334155; padding-top: 1rem;">
          <button type="button" (click)="prevQuestion()" [disabled]="currentIndex === 0" class="btn btn-secondary">
            &larr; Previous
          </button>

          <div>
            <button *ngIf="currentIndex < questions.length - 1" type="button" (click)="nextQuestion()" class="btn btn-primary">
              Next Question &rarr;
            </button>
            <button *ngIf="currentIndex === questions.length - 1" type="button" (click)="submitAll()" class="btn btn-success">
              Submit Diagnostic
            </button>
          </div>
        </div>
      </div>

      <!-- COMPLETED STATE: Summary & Explanations -->
      <div *ngIf="!loading && completed">

        <!-- Score Banner Card -->
        <div class="retent-card" style="text-align: center; padding: 2.75rem 2rem; margin-bottom: 1.75rem;">
          <div style="font-size: 3rem; margin-bottom: 0.75rem;">
            {{ (assessment?.scorePercentage || 0) >= 70 ? '' : '' }}
          </div>

          <h2 style="font-size: 1.85rem; font-weight: 800; color: #f8fafc; margin-bottom: 0.4rem;">
            {{ assessment?.assessmentType === 'REASSESSMENT' ? 'Skill Check Complete: Great Progress!' : 'Skill Check Complete!' }}
          </h2>

          <p style="color: #94a3b8; font-size: 0.95rem; max-width: 650px; margin: 0 auto 1.75rem auto; line-height: 1.5;">
            {{ assessment?.assessmentType === 'REASSESSMENT' 
                ? 'Awesome work! Your refreshed skills are now verified and your readiness score has been updated on your dashboard.' 
                : (assessment?.feedback || 'Your answers have been scored and your dashboard skills have been updated.') }}
          </p>

          <!-- Metrics Tiles -->
          <div style="display: flex; justify-content: center; gap: 1.5rem; flex-wrap: wrap; margin-bottom: 2rem;">
            <div style="background: #0f172a; border: 1px solid #334155; border-radius: 12px; padding: 1.25rem 2rem; min-width: 170px;">
              <div style="font-size: 0.75rem; color: #94a3b8; text-transform: uppercase; font-weight: 600;">
                Quiz Score
              </div>
              <div style="font-size: 2.5rem; font-weight: 800; color: #6366f1;">
                {{ assessment?.scorePercentage }}%
              </div>
              <div style="font-size: 0.8rem; color: #34d399; font-weight: 700;">
                {{ assessment?.correctAnswers }} / {{ assessment?.totalQuestions }} verified
              </div>
            </div>

            <div style="background: #0f172a; border: 1px solid #334155; border-radius: 12px; padding: 1.25rem 2rem; min-width: 170px;">
              <div style="font-size: 0.75rem; color: #94a3b8; text-transform: uppercase; font-weight: 600;">Time Elapsed</div>
              <div style="font-size: 2.5rem; font-weight: 800; color: #38bdf8; font-family: monospace;">
                {{ timerDisplay }}
              </div>
              <div style="font-size: 0.8rem; color: #64748b;">duration</div>
            </div>
          </div>

          <!-- Navigation Action Buttons -->
          <div style="display: flex; justify-content: center; gap: 1rem; flex-wrap: wrap;">
            <a routerLink="/" class="btn btn-primary" style="padding: 0.75rem 1.6rem; font-size: 0.95rem; font-weight: 700; box-shadow: 0 0 15px rgba(99, 102, 241, 0.4);">
              Back to Dashboard
            </a>
            <a [routerLink]="['/recovery', assessment?.project?.id || 1]" class="btn btn-success" style="padding: 0.75rem 1.6rem; font-size: 0.95rem;">
              Practice Exercises
            </a>
            <button type="button" (click)="generateFresh()" class="btn btn-secondary" style="padding: 0.75rem 1.6rem; font-size: 0.95rem;">
              Retake Quiz
            </button>
          </div>
        </div>

        <!-- Detailed Question Review List -->
        <div class="retent-card" style="margin-bottom: 1.75rem;">
          <h3 style="font-size: 1.1rem; font-weight: 700; color: #f8fafc; margin-bottom: 1.25rem; border-bottom: 1px solid #334155; padding-bottom: 0.75rem;">
            Answer Review &amp; Explanations
          </h3>

          <div *ngFor="let q of questions; let i = index"
               [style.border-color]="q.isCorrect ? '#22c55e' : '#ef4444'"
               style="border: 1px solid; border-radius: 10px; padding: 1.25rem; margin-bottom: 1rem; background: #0f172a;">

            <div style="display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 0.6rem;">
              <div style="font-size: 0.8rem; font-weight: 700; color: #94a3b8;">
                Q{{ i + 1 }} {{ q.skill?.name || 'Architecture Competency' }}
              </div>
              <span [style.background]="q.isCorrect ? 'rgba(34,197,94,0.15)' : 'rgba(239,68,68,0.15)'"
                    [style.color]="q.isCorrect ? '#86efac' : '#fca5a5'"
                    style="font-size: 0.75rem; font-weight: 700; padding: 0.25rem 0.65rem; border-radius: 9999px;">
                {{ q.isCorrect ? 'Verified' : 'Gap Identified' }}
              </span>
            </div>

            <div style="font-size: 0.9rem; color: #f8fafc; font-weight: 600; margin-bottom: 0.6rem; line-height: 1.4;">
              {{ q.prompt }}
            </div>

            <!-- Code snippet in review if present -->
            <div *ngIf="q.codeSnippet" style="background: #090d16; border: 1px solid #1e293b; border-radius: 6px; padding: 0.75rem; margin-bottom: 0.75rem;">
              <pre style="margin: 0; color: #38bdf8; font-size: 0.8rem; font-family: monospace;"><code>{{ q.codeSnippet }}</code></pre>
            </div>

            <div *ngIf="!q.isCorrect && q.userSelectedOptionIndex !== undefined" style="font-size: 0.85rem; color: #fca5a5; margin-bottom: 0.4rem;">
              <strong>Your Selected Answer:</strong> {{ getOptionLetter(q.userSelectedOptionIndex) }}. {{ parseOptions(q.optionsJson)[q.userSelectedOptionIndex] }}
            </div>

            <div style="font-size: 0.85rem; color: #86efac; margin-bottom: 0.6rem;">
              <strong>Correct Solution:</strong> {{ getOptionLetter(q.correctOptionIndex || 0) }}. {{ parseOptions(q.optionsJson)[q.correctOptionIndex || 0] }}
            </div>

            <div *ngIf="q.explanation" style="font-size: 0.8rem; color: #94a3b8; font-style: italic; border-top: 1px solid #1e293b; padding-top: 0.5rem; line-height: 1.45;">
              <strong>Engineering Insight:</strong> {{ q.explanation }}
            </div>
          </div>
        </div>

        <!-- Skill Impact Summary Table -->
        <div class="retent-card">
          <h3 style="font-size: 1.1rem; font-weight: 700; color: #f8fafc; margin-bottom: 1rem; border-bottom: 1px solid #334155; padding-bottom: 0.75rem;">
            Skill Retention Impact
          </h3>
          <div style="overflow-x: auto;">
            <table style="width: 100%; border-collapse: collapse; font-size: 0.85rem;">
              <thead>
                <tr style="color: #64748b; text-align: left; border-bottom: 1px solid #334155;">
                  <th style="padding: 0.6rem 0.75rem; font-weight: 600;">#</th>
                  <th style="padding: 0.6rem 0.75rem; font-weight: 600;">Skill Domain</th>
                  <th style="padding: 0.6rem 0.75rem; font-weight: 600;">Question Type</th>
                  <th style="padding: 0.6rem 0.75rem; font-weight: 600; text-align: center;">Outcome</th>
                </tr>
              </thead>
              <tbody>
                <tr *ngFor="let q of questions; let i = index"
                    [style.background]="i % 2 === 0 ? '#0f172a' : '#1e293b'">
                  <td style="padding: 0.6rem 0.75rem; color: #475569;">{{ i + 1 }}</td>
                  <td style="padding: 0.6rem 0.75rem; color: #cbd5e1; font-weight: 600;">{{ q.skill?.name || 'General Software Engineering' }}</td>
                  <td style="padding: 0.6rem 0.75rem; color: #94a3b8;">{{ q.questionType }}</td>
                  <td style="padding: 0.6rem 0.75rem; text-align: center;">
                    <span [style.color]="q.isCorrect ? '#22c55e' : '#ef4444'" style="font-weight: 800; font-size: 1.1rem;">
                      {{ q.isCorrect ? '' : '' }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

      </div>

    </div>
  `,
  styles: [`
    .option-card {
      display: flex;
      align-items: center;
      gap: 1rem;
      padding: 1rem 1.25rem;
      background: #0f172a;
      border: 1px solid #334155;
      border-radius: 8px;
      cursor: pointer;
      text-align: left;
      transition: all 0.2s;
      width: 100%;
    }
    .option-card:hover {
      border-color: #6366f1;
      background: rgba(99, 102, 241, 0.05);
    }
    .option-card.selected {
      border-color: #6366f1;
      background: rgba(99, 102, 241, 0.15);
      box-shadow: 0 0 10px rgba(99, 102, 241, 0.3);
    }
    .option-indicator {
      width: 32px;
      height: 32px;
      border-radius: 6px;
      background: #1e293b;
      border: 1px solid #475569;
      display: flex;
      align-items: center;
      justify-content: center;
      font-weight: 700;
      font-size: 0.85rem;
      color: #94a3b8;
      flex-shrink: 0;
    }
    .option-card.selected .option-indicator {
      background: #6366f1;
      color: white;
      border-color: #6366f1;
    }
    .key-kbd {
      background: #1e293b;
      padding: 2px 6px;
      border-radius: 4px;
      border: 1px solid #475569;
      color: #94a3b8;
      font-family: monospace;
      font-size: 0.75rem;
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
export class AssessmentComponent implements OnInit, OnDestroy {
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private api = inject(ApiService);
  private cdr = inject(ChangeDetectorRef);

  assessmentId = 1;
  assessment: any = null;
  questions: AssessmentQuestion[] = [];
  currentIndex = 0;
  answers: { [key: number]: number } = {};
  completed = false;
  loading = true;

  elapsedSeconds = 0;
  private timerRef: any;

  @HostListener('document:keydown', ['$event'])
  handleKey(e: KeyboardEvent) {
    if (this.completed) return;
    if (['1', '2', '3', '4'].includes(e.key)) {
      this.selectOption(Number(e.key) - 1);
    } else if (e.key === 'ArrowRight') {
      this.nextQuestion();
    } else if (e.key === 'ArrowLeft') {
      this.prevQuestion();
    }
  }

  get currentQuestion(): AssessmentQuestion | null {
    return this.questions[this.currentIndex] || null;
  }

  get answeredCount(): number {
    return Object.keys(this.answers).length;
  }

  get timerDisplay(): string {
    const m = Math.floor(this.elapsedSeconds / 60).toString().padStart(2, '0');
    const s = (this.elapsedSeconds % 60).toString().padStart(2, '0');
    return `${m}:${s}`;
  }

  ngOnInit() {
    this.route.params.subscribe(params => {
      const id = +params['id'];
      this.assessmentId = (!id || isNaN(id)) ? 1 : id;
      this.loadAssessment();
    });

    this.timerRef = setInterval(() => {
      if (!this.completed && !this.loading) {
        this.elapsedSeconds++;
      }
    }, 1000);
  }

  ngOnDestroy() {
    if (this.timerRef) {
      clearInterval(this.timerRef);
    }
  }

  loadAssessment() {
    this.loading = true;
    this.api.getAssessment(this.assessmentId).pipe(
      finalize(() => {
        this.loading = false;
        this.cdr.detectChanges();
      })
    ).subscribe({
      next: (res) => {
        this.loading = false;
        this.assessment = res.assessment;
        this.questions = res.questions || [];
        this.completed = this.assessment?.status === 'COMPLETED';

        if (this.questions.length === 0) {
          this.generateFresh();
          return;
        }

        if (this.completed) {
          for (const q of this.questions) {
            if (q.userSelectedOptionIndex !== undefined && q.userSelectedOptionIndex !== null) {
              this.answers[q.id] = q.userSelectedOptionIndex;
            }
          }
        }
        this.cdr.detectChanges();
      },
      error: () => {
        this.loading = false;
        this.noProjectsError = false;
        this.cdr.detectChanges();
      }
    });
  }

  generatingFresh = false;
  noProjectsError = false;

  generateFresh() {
    if (this.generatingFresh) return; // prevent infinite loop
    this.generatingFresh = true;
    this.loading = true;
    this.noProjectsError = false;

    // First get projects list so we have a valid project ID
    this.api.getProjects().subscribe({
      next: (projects: any[]) => {
        const projId = this.assessment?.project?.id || projects[0]?.id || null;
        if (!projId) {
          // No projects at all stop spinner and show upload CTA
          this.loading = false;
          this.generatingFresh = false;
          this.noProjectsError = true;
          return;
        }
        this.api.startDiagnostic(projId).subscribe({
          next: (newAssessment: any) => {
            this.generatingFresh = false;
            this.loading = false;
            this.assessmentId = newAssessment.id;
            this.router.navigate(['/assess', newAssessment.id]);
            this.loadAssessment();
          },
          error: (err: any) => {
            this.generatingFresh = false;
            this.loading = false;
            this.noProjectsError = true;
            console.error('Failed to generate diagnostic', err);
          }
        });
      },
      error: () => {
        this.loading = false;
        this.generatingFresh = false;
        this.noProjectsError = true;
      }
    });
  }

  parseOptions(optionsJson: string): string[] {
    try {
      return JSON.parse(optionsJson);
    } catch {
      return [];
    }
  }

  getOptionLetter(index?: number): string {
    if (index === undefined || index === null || index < 0) return '-';
    return String.fromCharCode(65 + index);
  }

  selectOption(optionIndex: number) {
    if (this.currentQuestion) {
      this.answers[this.currentQuestion.id] = optionIndex;
    }
  }

  nextQuestion() {
    if (this.currentIndex < this.questions.length - 1) {
      this.currentIndex++;
    }
  }

  prevQuestion() {
    if (this.currentIndex > 0) {
      this.currentIndex--;
    }
  }

  submitAll() {
    this.api.submitAssessment(this.assessmentId, this.answers).subscribe({
      next: (res) => {
        this.assessment = res;
        this.completed = true;
        this.loadAssessment();
      },
      error: (err) => alert('Submission failed: ' + err.message)
    });
  }
}
