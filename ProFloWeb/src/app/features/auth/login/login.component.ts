import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../../core/services/auth.service';
import { Router } from '@angular/router';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './login.component.html',
})
export class LoginComponent {
  private readonly router = inject(Router);
  private readonly formBuilder = inject(FormBuilder);
  private readonly changeDetector = inject(ChangeDetectorRef);
  private readonly authService = inject(AuthService);

  readonly loginForm = this.formBuilder.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(6)]],
  });

  submitted = false;
  isLoading = false;
  isPasswordVisible = false;
  errorMessage = '';
  successMessage = '';

  get emailControl() {
    return this.loginForm.controls.email;
  }

  get passwordControl() {
    return this.loginForm.controls.password;
  }

  togglePasswordVisibility(): void {
    this.isPasswordVisible = !this.isPasswordVisible;
  }

  onSubmit(): void {
    this.submitted = true;
    this.loginForm.markAllAsTouched();

    if (this.loginForm.invalid || this.isLoading) {
      return;
    }

    this.errorMessage = '';
    this.successMessage = '';
    this.isLoading = true;

    this.authService.login(this.loginForm.getRawValue()).subscribe({
      next: () => {
        this.isLoading = false;
        const role = this.authService.role();
        let destination = '/suppliers';
        if (role === 'TREASURY') {
          destination = '/invoices';
        } else if (role === 'APPROVER' || role === 'ADMIN') {
          destination = '/purchase-orders';
        }
        void this.router.navigate([destination]);
        this.changeDetector.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.isLoading = false;
        this.errorMessage = this.resolveErrorMessage(error.status);
        this.changeDetector.markForCheck();
      },
    });
  }

  private resolveErrorMessage(status: number): string {
    if (status === 401) {
      return 'Correo o contraseña incorrectos.';
    }
    if (status === 0) {
      return 'No fue posible conectar con el servidor. Inténtalo nuevamente.';
    }
    return 'Ocurrió un error al iniciar sesión. Inténtalo nuevamente.';
  }
}
