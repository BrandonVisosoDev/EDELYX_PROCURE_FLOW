import { Component, EventEmitter, inject, Input, OnInit, Output } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { SupplierRequest, SupplierResponse } from '../../../core/models/supplier.model';

@Component({
  selector: 'app-supplier-form',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './supplier-form.component.html',
})
export class SupplierFormComponent implements OnInit {
  private readonly formBuilder = inject(FormBuilder);

  @Input() supplier: SupplierResponse | null = null;
  @Input() errorMessage = '';
  @Output() readonly save = new EventEmitter<SupplierRequest>();
  @Output() readonly cancel = new EventEmitter<void>();

  readonly form = this.formBuilder.nonNullable.group({
    name: ['', [Validators.required, Validators.pattern(/\S/)]],
    taxId: ['', [Validators.required, Validators.pattern(/\S/)]],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    paymentTermsDays: [1, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
  });

  ngOnInit(): void {
    if (!this.supplier) {
      return;
    }

    this.form.patchValue({
      name: this.supplier.name,
      taxId: this.supplier.taxId,
      email: this.supplier.email,
      phone: this.supplier.phone ?? '',
      paymentTermsDays: this.supplier.paymentTermsDays,
    });
  }

  onSubmit(): void {
    this.form.markAllAsTouched();

    if (this.form.invalid) {
      return;
    }

    const request = this.form.getRawValue();
    this.save.emit({
      ...request,
      name: request.name.trim(),
      taxId: request.taxId.trim(),
      email: request.email.trim(),
      phone: request.phone.trim() || null,
    });
  }
}
