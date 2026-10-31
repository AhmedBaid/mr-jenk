import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API_URL } from '../../const/variables';
import { CreateProductRequest, ProductService } from './product.service';

describe('ProductService', () => {
  let service: ProductService;
  let httpTesting: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ProductService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('gets products with the supplied pagination and sorting options', () => {
    service.getProducts(2, 10, 'price,asc').subscribe();

    const request = httpTesting.expectOne((request) => request.url === `${API_URL}/products`
      && request.params.get('page') === '2'
      && request.params.get('size') === '10'
      && request.params.get('sort') === 'price,asc');
    expect(request.request.method).toBe('GET');
    request.flush({ content: [] });
  });

  it('gets the current user products with default pagination', () => {
    service.getMyProducts().subscribe();

    const request = httpTesting.expectOne((request) => request.url === `${API_URL}/products/me`
      && request.params.get('page') === '0'
      && request.params.get('size') === '20'
      && request.params.get('sort') === 'createdAt,desc');
    expect(request.request.method).toBe('GET');
    request.flush({ content: [] });
  });

  it('creates and updates products using their respective endpoints', () => {
    const product: CreateProductRequest = { name: 'Desk', description: null, price: 100, quantity: 2 };

    service.createProduct(product).subscribe();
    const createRequest = httpTesting.expectOne(`${API_URL}/products`);
    expect(createRequest.request.method).toBe('POST');
    expect(createRequest.request.body).toEqual(product);
    createRequest.flush({ id: 'product-1' });

    service.updateProduct('product-1', product).subscribe();
    const updateRequest = httpTesting.expectOne(`${API_URL}/products/product-1`);
    expect(updateRequest.request.method).toBe('PUT');
    expect(updateRequest.request.body).toEqual(product);
    updateRequest.flush({ id: 'product-1' });
  });

  it('uploads image files as multipart data', () => {
    const image = new File(['image'], 'photo.png', { type: 'image/png' });

    service.uploadImages([image], 'product-1').subscribe();

    const request = httpTesting.expectOne(`${API_URL}/media/images`);
    expect(request.request.method).toBe('POST');
    const body = request.request.body as FormData;
    expect(body.get('productId')).toBe('product-1');
    expect((body.getAll('files')[0] as File).name).toBe('photo.png');
    request.flush([]);
  });

  it('deletes products and URL-encodes image identifiers', () => {
    service.deleteProduct('product-1').subscribe();
    expect(httpTesting.expectOne(`${API_URL}/products/product-1`).request.method).toBe('DELETE');

    service.deleteImage('image/id').subscribe();
    expect(httpTesting.expectOne(`${API_URL}/media/images/image%2Fid`).request.method).toBe('DELETE');
  });
});
