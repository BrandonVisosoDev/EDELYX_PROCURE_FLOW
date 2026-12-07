import { ComponentFixture, TestBed } from '@angular/core/testing';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { SupplierFormComponent } from './supplier-form.component';

describe('SupplierFormComponent', () => {
  let fixture: ComponentFixture<SupplierFormComponent>;
  let component: SupplierFormComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SupplierFormComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(SupplierFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('does not emit when payment terms are zero', () => {
    component.form.patchValue({
      name: 'Proveedor',
      taxId: 'RFC-123',
      email: 'proveedor@example.com',
      paymentTermsDays: 0,
    });
    const saveSpy = vi.spyOn(component.save, 'emit');

    component.onSubmit();

    expect(component.form.controls.paymentTermsDays.hasError('min')).toBe(true);
    expect(saveSpy).not.toHaveBeenCalled();
  });

  it('does not emit fractional payment terms', () => {
    component.form.patchValue({
      name: 'Proveedor',
      taxId: 'RFC-123',
      email: 'proveedor@example.com',
      paymentTermsDays: 1.5,
    });
    const saveSpy = vi.spyOn(component.save, 'emit');

    component.onSubmit();

    expect(component.form.controls.paymentTermsDays.hasError('pattern')).toBe(true);
    expect(saveSpy).not.toHaveBeenCalled();
  });

  it('trims fields and sends an empty optional phone as null', () => {
    component.form.patchValue({
      name: '  Proveedor  ',
      taxId: ' RFC-123 ',
      email: 'proveedor@example.com',
      phone: '   ',
      paymentTermsDays: 1,
    });
    const saveSpy = vi.spyOn(component.save, 'emit');

    component.onSubmit();

    expect(saveSpy).toHaveBeenCalledWith({
      name: 'Proveedor',
      taxId: 'RFC-123',
      email: 'proveedor@example.com',
      phone: null,
      paymentTermsDays: 1,
    });
  });
});
